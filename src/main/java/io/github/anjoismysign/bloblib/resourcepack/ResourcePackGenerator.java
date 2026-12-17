package io.github.anjoismysign.bloblib.resourcepack;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.manager.BlobLibConfigManager;
import io.github.anjoismysign.bloblib.translatable.TranslatableItem;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Generates plugins/BlobLib/generated/resourcepack.zip out of what the server admin
 * placed in plugins/BlobLib/pack (see {@link PackIndex}).
 * <p>
 * Item models are selected through the CustomModelData string BlobLib writes for
 * the key of every TranslatableItem, falling back to the vanilla item, so players
 * without the resource pack still see the vanilla item. Equipment has no such
 * fallback in the client: players without the resource pack see no equipment layer.
 * <p>
 * If BetterModel or LibreArmors are enabled, the resource packs they generate are
 * merged in too (see {@link BetterModelSupport} and {@link LibreArmorsSupport}).
 * LibreArmors' goes last, so its core shaders win.
 */
public enum ResourcePackGenerator {
    INSTANCE;

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    // a fixed timestamp keeps the zip, and so its SHA-1, the same while its content is
    private static final long ENTRY_TIME = 315532800000L;

    // items from other plugins (WM-, LA-, ...) may not exist yet on the first tick:
    // WeaponMechanics, for one, loads its weapons a tick after it enables
    private static final int WAIT_ATTEMPTS = 30;
    private static final long WAIT_TICKS = 20L;

    // a newer build makes a build still waiting for items drop out
    private int generation;

    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "BlobLib-ResourcePack");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * The outcome of a build.
     *
     * @param zip       The generated zip, or null if there was nothing to build or it failed.
     * @param sha1      The SHA-1 of the zip, or null.
     * @param models    How many item models were mapped.
     * @param equipment How many equipment assets were generated.
     * @param failed    Whether the build failed.
     */
    public record Result(@Nullable Path zip,
                         @Nullable String sha1,
                         int models,
                         int equipment,
                         boolean failed) {
        public boolean isEmpty() {
            return zip == null && !failed;
        }
    }

    record MappedItem(@NotNull String key,
                              @NotNull Path model,
                              @NotNull Key itemModel) {
    }

    /**
     * @return The directory the resource pack is generated in.
     */
    @NotNull
    public Path outputDirectory() {
        return BlobLib.getInstance().getDataFolder().toPath().resolve("generated");
    }

    /**
     * @return The generated resource pack.
     */
    @NotNull
    public Path zip() {
        return outputDirectory().resolve("resourcepack.zip");
    }

    /**
     * Builds the resource pack. Must be called from the main thread: the
     * TranslatableItems are read in it, while the files are written asynchronously.
     * <p>
     * If the item of a TranslatableItem with a model cannot be built yet, because
     * it comes from a plugin that is still loading (such as WeaponMechanics), the
     * build waits for it, retrying every second for up to 30 seconds, before
     * leaving that model out.
     *
     * @param callback Called in the main thread once the build finishes.
     */
    public void build(@NotNull Consumer<Result> callback) {
        build(callback, ++generation, 0);
    }

    private void build(@NotNull Consumer<Result> callback,
                       int generation,
                       int attempt) {
        if (generation != this.generation || !BlobLib.getInstance().isEnabled())
            return;
        Logger logger = BlobLib.getInstance().getLogger();
        PackIndex.Snapshot snapshot = PackIndex.INSTANCE.snapshot();
        List<MappedItem> items = new ArrayList<>();
        Set<String> unmatched = new TreeSet<>(snapshot.models().keySet());
        Map<String, String> unbuilt = new TreeMap<>();
        Map<String, TranslatableItem> translatableItems = BlobLib.getInstance().getTranslatableItemManager().getDefault();
        for (Map.Entry<String, Path> entry : snapshot.models().entrySet()) {
            String key = entry.getKey();
            @Nullable TranslatableItem translatableItem = translatableItems.get(key);
            if (translatableItem == null)
                continue;
            unmatched.remove(key);
            ItemStack itemStack;
            try {
                itemStack = translatableItem.get();
            } catch (RuntimeException exception) {
                unbuilt.put(key, String.valueOf(exception.getMessage()));
                continue;
            }
            @Nullable Key itemModel = itemStack.getData(DataComponentTypes.ITEM_MODEL);
            if (itemModel == null)
                itemModel = itemStack.getType().getKey();
            items.add(new MappedItem(key, entry.getValue(), itemModel));
        }
        if (!unbuilt.isEmpty()) {
            if (attempt < WAIT_ATTEMPTS) {
                if (attempt == 0)
                    logger.info("Waiting for the items of " + String.join(", ", unbuilt.keySet()) +
                            " to be ready before generating the resource pack, they may come from a plugin that is still loading");
                Bukkit.getScheduler().runTaskLater(BlobLib.getInstance(), () -> build(callback, generation, attempt + 1), WAIT_TICKS);
                return;
            }
            unbuilt.forEach((key, message) -> logger.warning("Item model '" + key + "' is skipped, its TranslatableItem could not be built" +
                    (attempt > 0 ? " after waiting " + attempt * WAIT_TICKS / 20 + " seconds" : "") + ": " + message));
        }
        if (!unmatched.isEmpty())
            logger.warning("These item models have no TranslatableItem with the same key, so they are not in the resource pack: " +
                    String.join(", ", unmatched));
        Set<String> unmatchedEquipment = new TreeSet<>(snapshot.equipment().keySet());
        unmatchedEquipment.removeAll(translatableItems.keySet());
        if (!unmatchedEquipment.isEmpty())
            logger.warning("These equipment folders have no TranslatableItem with the same key: " +
                    String.join(", ", unmatchedEquipment));

        BlobLibConfigManager configManager = BlobLibConfigManager.getInstance();
        List<ExternalPack> external = new ArrayList<>();
        @Nullable ExternalPack betterModel = BetterModelSupport.INSTANCE.pack();
        if (betterModel != null && configManager.isMergeBetterModelPack())
            external.add(betterModel);
        @Nullable ExternalPack libreArmors = LibreArmorsSupport.INSTANCE.pack();
        if (libreArmors != null && configManager.isMergeLibreArmorsPack())
            external.add(libreArmors);
        Path packDirectory = PackIndex.INSTANCE.directory();
        Path output = outputDirectory();
        executor.execute(() -> {
            Result result;
            try {
                result = write(packDirectory, output, items, snapshot, external, logger, VanillaAssets::ensure);
            } catch (IOException | RuntimeException exception) {
                logger.severe("Could not generate the resource pack: " + exception);
                result = new Result(null, null, 0, 0, true);
            }
            Result finished = result;
            if (BlobLib.getInstance().isEnabled())
                Bukkit.getScheduler().runTask(BlobLib.getInstance(), () -> {
                    ResourcePackServer.INSTANCE.update(finished);
                    callback.accept(finished);
                });
        });
    }

    @NotNull
    static Result write(@NotNull Path packDirectory,
                        @NotNull Path output,
                        @NotNull List<MappedItem> items,
                        @NotNull PackIndex.Snapshot snapshot,
                        @NotNull List<ExternalPack> external,
                        @NotNull Logger logger,
                        @NotNull Supplier<@Nullable Path> vanillaAssets) throws IOException {
        Path extra = packDirectory.resolve("extra");
        Path textures = packDirectory.resolve("textures");
        Path packPng = packDirectory.resolve("pack.png");
        boolean hasExtra = !files(extra).isEmpty();
        boolean hasExternal = external.stream().anyMatch(pack -> !pack.files().isEmpty());
        if (items.isEmpty() && snapshot.equipment().isEmpty() && !hasExtra && !hasExternal)
            return new Result(null, null, 0, 0, false);

        // other plugins' packs may need a recent format (LibreArmors' does), so the real one is read for them too
        @Nullable Path vanilla = items.isEmpty() && !hasExternal ? null : vanillaAssets.get();
        Map<String, byte[]> entries = new TreeMap<>();
        String namespace = snapshot.namespace();

        // extra files go first, then other plugins' packs, so generated files replace them
        for (Path file : files(extra))
            entries.put(zipPath(extra, file), Files.readAllBytes(file));
        for (ExternalPack pack : external) {
            pack.files().forEach((path, bytes) -> {
                if (entries.put(path, bytes) != null)
                    logger.warning("'" + path + "', from plugins/BlobLib/pack/extra or another plugin's resource pack, is replaced by the one " +
                            pack.name() + " generates");
            });
        }
        if (Files.isRegularFile(packPng))
            entries.put("pack.png", Files.readAllBytes(packPng));
        put(entries, "pack.mcmeta", packMcmeta(vanilla, external, logger), logger);

        for (Path file : files(textures)) {
            String path = zipPath(textures, file);
            if (!PackIndex.isValidResourcePath(path)) {
                logger.warning("Texture '" + path + "' is skipped: texture paths are lowercase letters, digits, '_', '-', '.' and '/'");
                continue;
            }
            put(entries, "assets/" + namespace + "/textures/" + path, Files.readAllBytes(file), logger);
        }

        // item models, and the cases each vanilla item definition selects
        Map<Key, Map<String, String>> casesByItemModel = new TreeMap<>(Key.comparator());
        int models = 0;
        for (MappedItem item : items) {
            JsonObject model;
            try {
                model = JsonParser.parseString(Files.readString(item.model())).getAsJsonObject();
            } catch (IOException | RuntimeException exception) {
                logger.warning("Item model '" + item.model().getFileName() + "' is skipped, it is not valid JSON: " + exception.getMessage());
                continue;
            }
            if (!item.itemModel().namespace().equals(Key.MINECRAFT_NAMESPACE)) {
                logger.warning("Item model '" + item.key() + "' is skipped: its TranslatableItem uses the '" + item.itemModel().asString() +
                        "' item model, which is not a vanilla item. Remove the ItemModel from the TranslatableItem");
                continue;
            }
            model.remove("credit");
            model.remove("format_version");
            rewriteTextures(model, textures, namespace);
            String name = PackIndex.resourceName(item.key());
            put(entries, "assets/" + namespace + "/models/item/" + name + ".json", json(model), logger);
            casesByItemModel.computeIfAbsent(item.itemModel(), ignored -> new TreeMap<>())
                    .put(TranslatableItem.KEY_PREFIX + item.key(), namespace + ":item/" + name);
            models++;
        }
        for (Map.Entry<Key, Map<String, String>> entry : casesByItemModel.entrySet()) {
            String path = entry.getKey().value();
            put(entries, "assets/minecraft/items/" + path + ".json",
                    json(itemDefinition(VanillaAssets.itemDefinition(vanilla, path), entry.getValue())), logger);
        }

        // equipment assets, shared by every key with the same layers
        Map<String, PackIndex.EquipmentAsset> assets = new TreeMap<>();
        snapshot.equipment().values().forEach(asset -> assets.put(asset.name(), asset));
        for (PackIndex.EquipmentAsset asset : assets.values()) {
            JsonObject layers = new JsonObject();
            for (Map.Entry<String, Path> layer : asset.layers().entrySet()) {
                JsonObject texture = new JsonObject();
                texture.addProperty("texture", namespace + ":" + asset.name());
                JsonArray array = new JsonArray();
                array.add(texture);
                layers.add(layer.getKey(), array);
                put(entries, "assets/" + namespace + "/textures/entity/equipment/" + layer.getKey() + "/" + asset.name() + ".png",
                        Files.readAllBytes(layer.getValue()), logger);
            }
            JsonObject equipment = new JsonObject();
            equipment.add("layers", layers);
            put(entries, "assets/" + namespace + "/equipment/" + asset.name() + ".json", json(equipment), logger);
        }

        Files.createDirectories(output);
        Path temporary = output.resolve("resourcepack.zip.tmp");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(temporary))) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                ZipEntry zipEntry = new ZipEntry(entry.getKey());
                zipEntry.setTime(ENTRY_TIME);
                zip.putNextEntry(zipEntry);
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        Path zip = output.resolve("resourcepack.zip");
        Files.move(temporary, zip, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        String sha1 = sha1(zip);
        Files.writeString(output.resolve("resourcepack.zip.sha1"), sha1);
        return new Result(zip, sha1, models, assets.size(), false);
    }

    /**
     * Wraps a vanilla item definition into a select on the CustomModelData string at
     * index 0, where TranslatableItems keep their key, falling back to the vanilla model.
     */
    @NotNull
    private static JsonObject itemDefinition(@NotNull JsonObject vanilla,
                                             @NotNull Map<String, String> cases) {
        JsonObject definition = vanilla.deepCopy();
        JsonArray array = new JsonArray();
        cases.forEach((when, model) -> {
            JsonObject reference = new JsonObject();
            reference.addProperty("type", "minecraft:model");
            reference.addProperty("model", model);
            JsonObject entry = new JsonObject();
            entry.addProperty("when", when);
            entry.add("model", reference);
            array.add(entry);
        });
        JsonObject select = new JsonObject();
        select.addProperty("type", "minecraft:select");
        select.addProperty("property", "minecraft:custom_model_data");
        select.addProperty("index", 0);
        select.add("cases", array);
        select.add("fallback", vanilla.get("model"));
        definition.add("model", select);
        return definition;
    }

    /**
     * Points every texture the model takes from plugins/BlobLib/pack/textures to the
     * configured namespace. Textures that are not there are left as vanilla ones.
     */
    private static void rewriteTextures(@NotNull JsonObject model,
                                        @NotNull Path textures,
                                        @NotNull String namespace) {
        @Nullable JsonElement element = model.get("textures");
        if (element == null || !element.isJsonObject())
            return;
        JsonObject object = element.getAsJsonObject();
        for (String slot : new ArrayList<>(object.keySet())) {
            JsonElement value = object.get(slot);
            if (!value.isJsonPrimitive())
                continue;
            String texture = value.getAsString();
            if (texture.startsWith("#"))
                continue;
            String path = texture;
            int colon = texture.indexOf(':');
            if (colon >= 0) {
                if (!texture.substring(0, colon).equals(Key.MINECRAFT_NAMESPACE))
                    continue;
                path = texture.substring(colon + 1);
            }
            if (Files.isRegularFile(textures.resolve(path + ".png")))
                object.addProperty(slot, namespace + ":" + path);
        }
    }

    @NotNull
    private static byte[] packMcmeta(@Nullable Path vanilla,
                                     @NotNull List<ExternalPack> external,
                                     @NotNull Logger logger) {
        @Nullable VanillaAssets.PackFormat format = VanillaAssets.packFormat(vanilla);
        if (format == null) {
            logger.warning("Could not read the resource pack format of this version, the client may say the resource pack is incompatible");
            format = new VanillaAssets.PackFormat(65, 0);
        }
        JsonObject pack = new JsonObject();
        pack.addProperty("description", "Generated by BlobLib");
        // pack_format is left out: it is ignored since 1.21.9, and would fall outside a minor version range
        pack.addProperty("min_format", format.major());
        JsonArray maxFormat = new JsonArray();
        maxFormat.add(format.major());
        maxFormat.add(format.minor());
        pack.add("max_format", maxFormat);
        JsonObject root = new JsonObject();
        root.add("pack", pack);
        // overlay directories of other plugins' packs only apply if pack.mcmeta lists them
        @Nullable JsonObject overlays = overlays(external, logger);
        if (overlays != null)
            root.add("overlays", overlays);
        return json(root);
    }

    /**
     * Merges the 'overlays' sections of other plugins' packs into one, joining their entries.
     *
     * @return The merged section, or null if no pack has overlays.
     */
    @Nullable
    private static JsonObject overlays(@NotNull List<ExternalPack> external,
                                       @NotNull Logger logger) {
        @Nullable JsonObject merged = null;
        for (ExternalPack pack : external) {
            @Nullable JsonElement overlays = pack.overlays();
            if (overlays == null)
                continue;
            if (!overlays.isJsonObject() || !overlays.getAsJsonObject().has("entries")
                    || !overlays.getAsJsonObject().get("entries").isJsonArray()) {
                logger.warning("The overlays of " + pack.name() + "'s resource pack are skipped: they have no 'entries' list");
                continue;
            }
            JsonObject copy = overlays.getAsJsonObject().deepCopy();
            if (merged == null) {
                merged = copy;
                continue;
            }
            merged.getAsJsonArray("entries").addAll(copy.getAsJsonArray("entries"));
        }
        return merged;
    }

    private static void put(@NotNull Map<String, byte[]> entries,
                            @NotNull String path,
                            byte @NotNull [] bytes,
                            @NotNull Logger logger) {
        if (entries.put(path, bytes) != null)
            logger.warning("'" + path + "', from plugins/BlobLib/pack/extra or another plugin's resource pack, is replaced by the one BlobLib generates");
    }

    private static byte @NotNull [] json(@NotNull JsonObject object) {
        return GSON.toJson(object).getBytes(StandardCharsets.UTF_8);
    }

    @NotNull
    private static String zipPath(@NotNull Path root,
                                  @NotNull Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    @NotNull
    private static List<Path> files(@NotNull Path directory) throws IOException {
        if (!Files.isDirectory(directory))
            return List.of();
        try (Stream<Path> stream = Files.walk(directory)) {
            return stream.filter(Files::isRegularFile)
                    .filter(file -> !file.getFileName().toString().equals(".DS_Store"))
                    .sorted()
                    .toList();
        }
    }

    @NotNull
    private static String sha1(@NotNull Path file) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-1");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
        try (DigestInputStream inputStream = new DigestInputStream(Files.newInputStream(file), digest)) {
            inputStream.transferTo(OutputStream.nullOutputStream());
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    @NotNull
    static String sha1(byte @NotNull [] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}

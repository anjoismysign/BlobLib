package io.github.anjoismysign.bloblib.resourcepack;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.manager.BlobLibConfigManager;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import net.kyori.adventure.key.Key;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Knows which files the server admin placed in plugins/BlobLib/pack, and maps them
 * to TranslatableItems by their key.
 * <ul>
 *     <li>{@code models/<key>.json}: the item model of the TranslatableItem.</li>
 *     <li>{@code textures/**}: the textures item models point to, as if they were
 *     in the minecraft namespace (for example {@code "item/slap"} is
 *     {@code textures/item/slap.png}).</li>
 *     <li>{@code equipment/<folder>/<layer>.png}: equipment layers, such as
 *     {@code humanoid.png}, {@code humanoid_leggings.png} or {@code wings.png}.
 *     A folder with an {@code items.txt} is a set, worn by every TranslatableItem
 *     key it lists (one per line, '#' for comments), and the client picks the
 *     layer by slot. A folder without it is worn by the TranslatableItem whose key
 *     is the folder's name. The equipment asset is named after the folder.</li>
 *     <li>{@code extra/**}: copied into the resource pack as it is.</li>
 *     <li>{@code armors/<set>.bbmodel}: 3D armor sets LibreArmors builds, each with an
 *     optional {@code <set>.yml} next to it (see {@link LibreArmorsSupport}).</li>
 * </ul>
 */
public enum PackIndex {
    INSTANCE;

    /**
     * The namespace generated assets are placed in unless configured otherwise.
     */
    public static final String DEFAULT_NAMESPACE = "bloblib";

    /**
     * The file that turns an equipment folder into a set worn by several
     * TranslatableItems, listing one key per line.
     */
    public static final String ITEMS_FILE = "items.txt";

    private static final Pattern LAYER = Pattern.compile("[a-z0-9_]+");
    private static final Pattern RESOURCE_PATH = Pattern.compile("[a-z0-9_.\\-/]+");

    private volatile Snapshot snapshot = Snapshot.EMPTY;
    private final Set<String> warnedEquipment = ConcurrentHashMap.newKeySet();

    /**
     * The equipment of one folder in plugins/BlobLib/pack/equipment, worn by one
     * TranslatableItem, or by every TranslatableItem its items.txt lists.
     *
     * @param name   The name of the equipment asset, in the configured namespace.
     * @param layers The layer textures, by layer type.
     */
    public record EquipmentAsset(@NotNull String name,
                                 @NotNull Map<String, Path> layers) {
    }

    /**
     * @param namespace The namespace generated assets are placed in.
     * @param models    The item model files, by TranslatableItem key.
     * @param equipment The equipment assets, by TranslatableItem key.
     */
    public record Snapshot(@NotNull String namespace,
                           @NotNull Map<String, Path> models,
                           @NotNull Map<String, EquipmentAsset> equipment) {
        static final Snapshot EMPTY = new Snapshot(DEFAULT_NAMESPACE, Map.of(), Map.of());
    }

    /**
     * @return The directory the server admin places the resource pack files in.
     */
    @NotNull
    public Path directory() {
        return BlobLib.getInstance().getDataFolder().toPath().resolve("pack");
    }

    /**
     * @return What the last {@link #scan()} found.
     */
    @NotNull
    public Snapshot snapshot() {
        return snapshot;
    }

    /**
     * Converts a TranslatableItem key into a valid resource location path,
     * such as 'SAB.Slap' into 'sab.slap'.
     *
     * @param key The key of the TranslatableItem.
     * @return The resource location path.
     */
    @NotNull
    public static String resourceName(@NotNull String key) {
        return key.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_.\\-]", "_");
    }

    /**
     * @param path A path inside a namespace, such as 'item/slap'.
     * @return Whether the client accepts it as a resource location path.
     */
    public static boolean isValidResourcePath(@NotNull String path) {
        return RESOURCE_PATH.matcher(path).matches();
    }

    /**
     * Reads plugins/BlobLib/pack again, creating its folders if missing, and the
     * namespace from 'Settings.Resource-Pack-Namespace'.
     */
    public void scan() {
        snapshot = scan(directory(), BlobLibConfigManager.getInstance().getResourcePackNamespace(),
                BlobLib.getInstance().getLogger());
        warnedEquipment.clear();
    }

    @NotNull
    static Snapshot scan(@NotNull Path directory,
                         @NotNull String namespace,
                         @NotNull Logger logger) {
        try {
            for (String child : new String[]{"models", "textures", "equipment", "extra", "armors"})
                Files.createDirectories(directory.resolve(child));
        } catch (IOException exception) {
            logger.severe("Could not create " + directory + ": " + exception.getMessage());
        }
        return new Snapshot(namespace, scanModels(directory.resolve("models"), logger),
                scanEquipment(directory.resolve("equipment"), logger));
    }

    @NotNull
    private static Map<String, Path> scanModels(@NotNull Path directory,
                                         @NotNull Logger logger) {
        Map<String, Path> models = new TreeMap<>();
        Map<String, String> resourceNames = new TreeMap<>();
        for (Path file : list(directory, logger)) {
            String fileName = file.getFileName().toString();
            if (!Files.isRegularFile(file) || !fileName.endsWith(".json"))
                continue;
            String key = fileName.substring(0, fileName.length() - ".json".length());
            @Nullable String clash = resourceNames.putIfAbsent(resourceName(key), key);
            if (clash != null) {
                logger.warning("Item model '" + fileName + "' is skipped because its name is the same as '" +
                        clash + ".json' once lowercased");
                continue;
            }
            models.put(key, file);
        }
        return Collections.unmodifiableMap(models);
    }

    @NotNull
    private static Map<String, EquipmentAsset> scanEquipment(@NotNull Path directory,
                                                             @NotNull Logger logger) {
        Map<String, String> resourceNames = new TreeMap<>();
        // which folder each key took its equipment from, to report keys claimed twice
        Map<String, String> claimedBy = new TreeMap<>();
        Map<String, EquipmentAsset> equipment = new TreeMap<>();
        List<Path> folders = list(directory, logger).stream()
                .filter(Files::isDirectory)
                .toList();
        // sets go first: a key listed in an items.txt wins over a folder named after it
        List<Path> sets = folders.stream().filter(folder -> Files.isRegularFile(folder.resolve(ITEMS_FILE))).toList();
        List<Path> singles = folders.stream().filter(folder -> !sets.contains(folder)).toList();
        for (Path folder : sets) {
            String folderName = folder.getFileName().toString();
            List<String> keys;
            try {
                keys = Files.readAllLines(folder.resolve(ITEMS_FILE), StandardCharsets.UTF_8).stream()
                        .map(String::strip)
                        .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                        .distinct()
                        .toList();
            } catch (IOException exception) {
                logger.warning("Equipment '" + folderName + "' is skipped, its " + ITEMS_FILE + " could not be read: " + exception.getMessage());
                continue;
            }
            if (keys.isEmpty()) {
                logger.warning("Equipment '" + folderName + "' is skipped: its " + ITEMS_FILE + " lists no TranslatableItem key");
                continue;
            }
            @Nullable EquipmentAsset asset = asset(folder, resourceNames, logger);
            if (asset == null)
                continue;
            for (String key : keys)
                claim(key, asset, folderName, equipment, claimedBy, logger);
        }
        for (Path folder : singles) {
            String key = folder.getFileName().toString();
            @Nullable EquipmentAsset asset = asset(folder, resourceNames, logger);
            if (asset != null)
                claim(key, asset, key, equipment, claimedBy, logger);
        }
        return Collections.unmodifiableMap(equipment);
    }

    private static void claim(@NotNull String key,
                              @NotNull EquipmentAsset asset,
                              @NotNull String folderName,
                              @NotNull Map<String, EquipmentAsset> equipment,
                              @NotNull Map<String, String> claimedBy,
                              @NotNull Logger logger) {
        @Nullable String previous = claimedBy.putIfAbsent(key, folderName);
        if (previous != null) {
            logger.warning("TranslatableItem '" + key + "' already wears the equipment of '" + previous +
                    "', so it is ignored in '" + folderName + "'");
            return;
        }
        equipment.put(key, asset);
    }

    /**
     * Reads the layers of an equipment folder, named after the folder.
     *
     * @return The asset, or null if it has no valid layer or its name is taken.
     */
    @Nullable
    private static EquipmentAsset asset(@NotNull Path folder,
                                        @NotNull Map<String, String> resourceNames,
                                        @NotNull Logger logger) {
        String folderName = folder.getFileName().toString();
        Map<String, Path> layers = new TreeMap<>();
        for (Path file : list(folder, logger)) {
            String fileName = file.getFileName().toString();
            if (!Files.isRegularFile(file) || !fileName.endsWith(".png"))
                continue;
            String layer = fileName.substring(0, fileName.length() - ".png".length());
            if (!LAYER.matcher(layer).matches()) {
                logger.warning("Equipment layer '" + folderName + "/" + fileName + "' is skipped: " +
                        "layer names are lowercase, such as humanoid, humanoid_leggings or wings");
                continue;
            }
            layers.put(layer, file);
        }
        if (layers.isEmpty()) {
            logger.warning("Equipment '" + folderName + "' is skipped: it has no layer texture, such as humanoid.png, " +
                    "humanoid_leggings.png or wings.png");
            return null;
        }
        String name = resourceName(folderName);
        @Nullable String clash = resourceNames.putIfAbsent(name, folderName);
        if (clash != null) {
            logger.warning("Equipment '" + folderName + "' is skipped because its name is the same as '" +
                    clash + "' once lowercased");
            return null;
        }
        return new EquipmentAsset(name, Collections.unmodifiableMap(layers));
    }

    @NotNull
    private static List<Path> list(@NotNull Path directory,
                                   @NotNull Logger logger) {
        if (!Files.isDirectory(directory))
            return List.of();
        try (Stream<Path> stream = Files.list(directory)) {
            return stream.sorted().toList();
        } catch (IOException exception) {
            logger.warning("Could not read " + directory + ": " + exception.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Makes the ItemStack of a TranslatableItem wear its equipment from
     * plugins/BlobLib/pack/equipment, replacing the asset only.
     * <p>
     * The rest of the equippable data (slot, sounds, flags) comes from the
     * Equippable set in the TranslatableItem configuration, or from its material
     * if there is none. A configured Equippable with an AssetId of its own is left
     * untouched, unless it is in the resource pack's namespace.
     * <p>
     * If the equipment was removed from the pack, the ItemStack goes back to the
     * asset of its material.
     *
     * @param key       The key of the TranslatableItem.
     * @param itemStack The ItemStack to apply the equipment to.
     */
    public void applyEquipment(@NotNull String key,
                               @NotNull ItemStack itemStack) {
        Snapshot snapshot = this.snapshot;
        String namespace = snapshot.namespace();
        @Nullable EquipmentAsset asset = snapshot.equipment().get(key);
        @Nullable Equippable current = itemStack.getData(DataComponentTypes.EQUIPPABLE);
        @Nullable Key currentAsset = current == null ? null : current.assetId();
        boolean generated = currentAsset != null && namespace.equals(currentAsset.namespace());
        ItemType itemType = itemStack.getType().asItemType();
        @Nullable Equippable base = itemType == null ? null : itemType.getDefaultData(DataComponentTypes.EQUIPPABLE);
        if (asset == null) {
            if (generated && snapshot.equipment().values().stream()
                    .noneMatch(other -> other.name().equals(currentAsset.value())))
                itemStack.setData(DataComponentTypes.EQUIPPABLE, current.toBuilder()
                        .assetId(base == null ? null : base.assetId())
                        .build());
            return;
        }
        // an asset written in the configuration, such as 'minecraft:iron', is kept;
        // the material's own asset is only there because nothing was configured
        if (currentAsset != null && !generated && itemStack.isDataOverridden(DataComponentTypes.EQUIPPABLE))
            return;
        @Nullable Equippable template = current != null ? current : base;
        if (template == null) {
            if (warnedEquipment.add(key))
                BlobLib.getInstance().getLogger().warning("Equipment '" + key + "' is not applied: its TranslatableItem's material, " +
                        itemStack.getType().name() + ", cannot be equipped. Use an armor piece, a head or an elytra as its material, " +
                        "or give it an Equippable");
            return;
        }
        itemStack.setData(DataComponentTypes.EQUIPPABLE, template.toBuilder()
                .assetId(Key.key(namespace, asset.name()))
                .build());
    }
}

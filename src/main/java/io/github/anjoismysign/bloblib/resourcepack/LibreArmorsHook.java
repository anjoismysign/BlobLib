package io.github.anjoismysign.bloblib.resourcepack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.aceonion.librearmors.api.LibreArmorsApi;
import io.github.aceonion.librearmors.api.event.LibreArmorsCollectModelsEvent;
import io.github.aceonion.librearmors.api.event.LibreArmorsPackBuildEvent;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * The only class touching LibreArmors' API. Only loaded once LibreArmors is on the server.
 */
final class LibreArmorsHook implements Listener {
    // BlobLib writes its own
    private static final Set<String> SKIPPED = Set.of("pack.mcmeta", "pack.png");

    private final Plugin plugin;
    private final Supplier<List<File>> modelFolders;
    private final Consumer<ExternalPack> consumer;

    private LibreArmorsHook(@NotNull Plugin plugin,
                            @NotNull Supplier<List<File>> modelFolders,
                            @NotNull Consumer<ExternalPack> consumer) {
        this.plugin = plugin;
        this.modelFolders = modelFolders;
        this.consumer = consumer;
    }

    /**
     * Listens to LibreArmors' builds. Registered before LibreArmors enables, so its
     * first build, while it enables, already reads BlobLib's armors and is merged.
     *
     * @param modelFolders The folders of .bbmodel files LibreArmors reads on each build.
     * @param consumer     Called with LibreArmors' resource pack after each build.
     */
    static void subscribe(@NotNull Plugin plugin,
                          @NotNull Supplier<List<File>> modelFolders,
                          @NotNull Consumer<ExternalPack> consumer) throws IOException {
        Bukkit.getPluginManager().registerEvents(new LibreArmorsHook(plugin, modelFolders, consumer), plugin);
        // in case LibreArmors was enabled first, its first build was missed
        @Nullable LibreArmorsApi api = api();
        @Nullable File packRoot = api == null ? null : api.getPackRoot();
        if (packRoot != null)
            consumer.accept(read(packRoot.toPath()));
    }

    /**
     * Asks LibreArmors to rebuild its pack, if it is enabled.
     */
    static void reload() {
        @Nullable LibreArmorsApi api = api();
        if (api != null)
            api.reload();
    }

    @Nullable
    private static LibreArmorsApi api() {
        return Bukkit.getServicesManager().load(LibreArmorsApi.class);
    }

    @EventHandler
    public void onCollect(LibreArmorsCollectModelsEvent event) {
        modelFolders.get().forEach(event::addModelFolder);
    }

    @EventHandler
    public void onBuild(LibreArmorsPackBuildEvent event) {
        try {
            consumer.accept(read(event.getPackRoot().toPath()));
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not read LibreArmors' resource pack at " + event.getPackRoot() + ": " + exception);
        }
    }

    @NotNull
    private static ExternalPack read(@NotNull Path packRoot) throws IOException {
        Map<String, byte[]> files = new HashMap<>();
        @Nullable JsonElement overlays = null;
        try (Stream<Path> stream = Files.walk(packRoot)) {
            for (Path file : stream.filter(Files::isRegularFile).toList()) {
                String path = packRoot.relativize(file).toString().replace('\\', '/');
                if (file.getFileName().toString().equals(".DS_Store"))
                    continue;
                if (path.equals("pack.mcmeta")) {
                    overlays = overlays(Files.readString(file, StandardCharsets.UTF_8));
                    continue;
                }
                if (SKIPPED.contains(path))
                    continue;
                files.put(path, Files.readAllBytes(file));
            }
        }
        return new ExternalPack(LibreArmorsSupport.PLUGIN_NAME, files, overlays);
    }

    @Nullable
    private static JsonElement overlays(@NotNull String packMcmeta) {
        try {
            JsonElement meta = JsonParser.parseString(packMcmeta);
            if (!meta.isJsonObject())
                return null;
            JsonObject object = meta.getAsJsonObject();
            return object.has("overlays") && !object.get("overlays").isJsonNull() ? object.get("overlays") : null;
        } catch (RuntimeException exception) {
            return null;
        }
    }
}

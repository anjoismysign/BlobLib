package io.github.anjoismysign.bloblib.resourcepack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.BetterModelPlatform;
import kr.toxicity.model.api.bukkit.event.BukkitEventApplication;
import kr.toxicity.model.api.event.PluginEndReloadEvent;
import kr.toxicity.model.api.pack.PackByte;
import kr.toxicity.model.api.pack.PackResult;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The only class touching BetterModel's API. Only loaded once BetterModel is enabled.
 */
final class BetterModelHook {
    // BlobLib writes its own
    private static final Set<String> SKIPPED = Set.of("pack.mcmeta", "pack.png");

    private BetterModelHook() {
    }

    static void subscribe(@NotNull Plugin plugin,
                          @NotNull Consumer<ExternalPack> consumer) {
        BetterModel.platform().eventBus().subscribe(BukkitEventApplication.of(plugin), PluginEndReloadEvent.class, event -> {
            if (event.result() instanceof BetterModelPlatform.ReloadResult.Success success)
                consumer.accept(read(success.packResult()));
        });
    }

    /**
     * Reads the pack from memory, so it works whatever BetterModel's 'pack-type' is,
     * 'none' included.
     */
    @NotNull
    private static ExternalPack read(@NotNull PackResult result) {
        Map<String, byte[]> files = new HashMap<>();
        result.stream().forEach(packByte -> add(files, packByte));
        @Nullable JsonElement overlays = null;
        JsonElement meta = result.meta().toJson();
        if (meta.isJsonObject()) {
            JsonObject object = meta.getAsJsonObject();
            if (object.has("overlays") && !object.get("overlays").isJsonNull())
                overlays = object.get("overlays");
        }
        return new ExternalPack(BetterModelSupport.PLUGIN_NAME, files, overlays);
    }

    private static void add(@NotNull Map<String, byte[]> files,
                            @NotNull PackByte packByte) {
        String path = packByte.path().path();
        if (SKIPPED.contains(path))
            return;
        files.put(path, packByte.bytes());
    }
}

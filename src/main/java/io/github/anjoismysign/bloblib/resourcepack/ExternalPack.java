package io.github.anjoismysign.bloblib.resourcepack;

import com.google.gson.JsonElement;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A resource pack another plugin generated, merged into the one BlobLib generates.
 *
 * @param name     The name of the plugin that generated it, for logging.
 * @param files    Its files by zip path, overlay directories included, without
 *                 pack.mcmeta and pack.png.
 * @param overlays The 'overlays' section of its pack.mcmeta, or null if it has none.
 */
public record ExternalPack(@NotNull String name,
                           @NotNull Map<String, byte[]> files,
                           @Nullable JsonElement overlays) {

    public ExternalPack {
        files = Map.copyOf(files);
        overlays = overlays == null ? null : overlays.deepCopy();
    }
}

package io.github.anjoismysign.bloblib.storage.cache;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.holoworld.cache.FileCache;
import io.github.anjoismysign.holoworld.format.AssetFormat;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

/**
 * The binary cache of parsed data asset files, enabled by 'Settings.Cache-Assets'.
 * <p>
 * Parsing YAML is most of the time assets take to load, so each asset file is
 * cached already parsed, and read from the cache while the file keeps its size and
 * last modified time. Building assets (items, inventories, etc.) still happens on
 * every load, since it depends on the server.
 * <p>
 * Everything is stored inside plugins/BlobLib/cache, never next to the assets:
 * <ul>
 *     <li>assets.bin: BlobLib's and every BlobPlugin's data assets</li>
 *     <li>custom-assets.bin: the custom assets of
 *     {@link io.github.anjoismysign.bloblib.manager.PluginManager#addAssetManager},
 *     {@link io.github.anjoismysign.bloblib.manager.PluginManager#addGeneratorManager} and
 *     {@link io.github.anjoismysign.bloblib.manager.PluginManager#addIdentityManager}</li>
 * </ul>
 * Deleting the directory is always safe: it is rebuilt on the next load.
 */
public enum AssetCache {
    INSTANCE;

    @Nullable
    private volatile FileCache assets;

    /**
     * @return the directory the cache is stored in
     */
    @NotNull
    public File directory() {
        return new File(BlobLib.getInstance().getDataFolder(), "cache");
    }

    /**
     * Enables or disables the cache. Disabling it deletes the stored cache.
     *
     * @param enabled Whether 'Settings.Cache-Assets' is enabled
     */
    public synchronized void reload(boolean enabled) {
        File directory = directory();
        if (enabled) {
            if (assets == null)
                assets = new FileCache(new File(directory, "assets.bin"), ConfigCodec.VERSION);
            if (AssetFormat.cache() == null)
                AssetFormat.enableCache(new File(directory, "custom-assets.bin"));
            return;
        }
        assets = null;
        AssetFormat.disableCache();
        for (String name : new String[]{"assets.bin", "custom-assets.bin"}) {
            File file = new File(directory, name);
            if (file.exists() && !file.delete())
                BlobLib.getInstance().getLogger().warning("Could not delete " + file);
        }
        File[] remaining = directory.listFiles();
        if (remaining != null && remaining.length == 0)
            directory.delete();
    }

    /**
     * @return the cache of BlobLib's and BlobPlugins' data assets, or {@code null}
     * if 'Settings.Cache-Assets' is disabled
     */
    @Nullable
    public FileCache assets() {
        return assets;
    }

    /**
     * Writes every cache that changed to disk. Safe to call from any thread.
     */
    public void flush() {
        flush(assets);
        flush(AssetFormat.cache());
    }

    private static void flush(@Nullable FileCache cache) {
        if (cache == null)
            return;
        try {
            cache.flush();
        } catch (IOException exception) {
            BlobLib.getInstance().getLogger().log(Level.WARNING, "Could not write " + cache.storage(), exception);
        }
    }
}

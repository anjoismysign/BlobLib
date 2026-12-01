package io.github.anjoismysign.bloblib.storage.centralization;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Remembers which asset files an asset manager already read since its last reload.
 * <p>
 * With asset centralization, BlobLib and every BlobPlugin resolve to the same
 * directory, so scanning it again for each BlobPlugin must only read the files
 * that were not read yet (such as default files a BlobPlugin just detached).
 */
public final class LoadedFileRegistry {
    private final Set<String> loaded = new HashSet<>();
    private final Map<String, Set<String>> byPlugin = new HashMap<>();

    /**
     * Forgets every file.
     */
    public void clear() {
        loaded.clear();
        byPlugin.clear();
    }

    /**
     * Claims a file before reading it.
     *
     * @param file       the file
     * @param pluginName the BlobPlugin reading it, null if BlobLib
     * @return true if it was not read yet and should be read now
     */
    public boolean claim(@NotNull File file, @Nullable String pluginName) {
        String key = file.getAbsoluteFile().toPath().normalize().toString();
        if (!loaded.add(key))
            return false;
        if (pluginName != null)
            byPlugin.computeIfAbsent(pluginName, k -> new HashSet<>()).add(key);
        return true;
    }

    /**
     * Forgets the files a BlobPlugin read, so they're read again on its next load.
     *
     * @param pluginName the BlobPlugin
     */
    public void release(@NotNull String pluginName) {
        Set<String> keys = byPlugin.remove(pluginName);
        if (keys != null)
            loaded.removeAll(keys);
    }
}

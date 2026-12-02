package io.github.anjoismysign.bloblib.storage.centralization;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.github.anjoismysign.bloblib.domain.DataAssetType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Tracks every asset file that was centralized from a BlobPlugin's directory
 * into BlobLib's directory, so the centralization can be reverted.
 * <p>
 * Files a server admin creates directly inside BlobLib's directory are never
 * tracked, so reverting leaves them in BlobLib.
 * Stored as JSON.
 */
public final class CentralizationIndex {
    private static final int VERSION = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path path;
    private final Map<String, Entry> entries = new LinkedHashMap<>();

    /**
     * How a file came to be inside BlobLib's directory.
     */
    public enum Origin {
        /**
         * Moved out of a BlobPlugin's directory.
         */
        MOVED,
        /**
         * Detached by a BlobPlugin straight into BlobLib's directory
         * while centralization was enabled.
         */
        DETACHED
    }

    /**
     * A tracked file.
     *
     * @param plugin    The name of the BlobPlugin the file belongs to
     * @param assetType The asset type, which decides the asset directory
     * @param path      The path relative to the asset directory, using '/'
     * @param origin    How the file came to be inside BlobLib's directory
     * @param timestamp When it was tracked, in ISO-8601
     */
    public record Entry(@NotNull String plugin,
                        @NotNull DataAssetType assetType,
                        @NotNull String path,
                        @NotNull Origin origin,
                        @NotNull String timestamp) {

        @NotNull
        public String key() {
            return CentralizationIndex.key(assetType, path);
        }
    }

    private record Document(int version, List<Entry> entries) {
    }

    private CentralizationIndex(@NotNull Path path) {
        this.path = path;
    }

    /**
     * Reads the index from disk. A missing file is an empty index.
     *
     * @param path The JSON file
     * @return The index
     * @throws IOException If the file exists but cannot be read or parsed
     */
    @NotNull
    public static CentralizationIndex read(@NotNull Path path) throws IOException {
        Objects.requireNonNull(path, "'path' cannot be null");
        CentralizationIndex index = new CentralizationIndex(path);
        if (!Files.isRegularFile(path))
            return index;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            @Nullable Document document = GSON.fromJson(reader, Document.class);
            if (document == null || document.entries() == null)
                return index;
            for (Entry entry : document.entries()) {
                if (entry == null || entry.plugin() == null || entry.assetType() == null
                        || entry.path() == null || entry.origin() == null)
                    continue;
                index.entries.put(entry.key(), entry);
            }
        } catch (JsonParseException exception) {
            throw new IOException("Malformed centralization index: " + path, exception);
        }
        return index;
    }

    @NotNull
    static String key(@NotNull DataAssetType assetType, @NotNull String relativePath) {
        return assetType.name() + ":" + relativePath;
    }

    public boolean contains(@NotNull DataAssetType assetType, @NotNull String relativePath) {
        return entries.containsKey(key(assetType, relativePath));
    }

    public void add(@NotNull String plugin,
                    @NotNull DataAssetType assetType,
                    @NotNull String relativePath,
                    @NotNull Origin origin) {
        Entry entry = new Entry(plugin, assetType, relativePath, origin, Instant.now().toString());
        entries.putIfAbsent(entry.key(), entry);
    }

    public void remove(@NotNull Entry entry) {
        entries.remove(entry.key());
    }

    /**
     * Moves an entry to a new relative path, keeping its plugin, origin and timestamp.
     *
     * @return whether an entry was tracked at {@code fromPath}
     */
    public boolean rename(@NotNull DataAssetType assetType,
                          @NotNull String fromPath,
                          @NotNull String toPath) {
        @Nullable Entry entry = entries.remove(key(assetType, fromPath));
        if (entry == null)
            return false;
        Entry renamed = new Entry(entry.plugin(), assetType, toPath, entry.origin(), entry.timestamp());
        entries.put(renamed.key(), renamed);
        return true;
    }

    @NotNull
    public Collection<Entry> entries() {
        return Collections.unmodifiableCollection(new ArrayList<>(entries.values()));
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public int size() {
        return entries.size();
    }

    /**
     * Writes the index to disk, or deletes the file if the index is empty.
     * Writes to a temporary file first so a crash never leaves a half-written index.
     *
     * @throws IOException If writing fails
     */
    public void save() throws IOException {
        if (entries.isEmpty()) {
            Files.deleteIfExists(path);
            return;
        }
        Path parent = path.getParent();
        if (parent != null)
            Files.createDirectories(parent);
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
            GSON.toJson(new Document(VERSION, new ArrayList<>(entries.values())), writer);
        }
        Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
    }

    @NotNull
    public Path getPath() {
        return path;
    }
}

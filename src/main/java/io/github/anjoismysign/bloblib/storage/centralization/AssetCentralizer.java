package io.github.anjoismysign.bloblib.storage.centralization;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.domain.DataAssetType;
import io.github.anjoismysign.bloblib.manager.BlobPlugin;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * Centralizes BlobPlugins' BlobLib assets (BlobMessage, BlobSound, BlobInventory,
 * TranslatableItem, TagSet, ...) inside BlobLib's directory when
 * 'Settings.Centralize-Assets' is enabled.
 * <p>
 * A pass is all-or-nothing: if any file cannot be moved because a file already
 * exists at its destination, no file is moved.
 * Every moved file is tracked in a JSON index so the pass can be reverted.
 * LootTables are not centralized since they only live inside BlobLib.
 */
public enum AssetCentralizer {
    INSTANCE;

    public static final String INDEX_FILE_NAME = "centralized-assets-index.json";
    private static final String DS_STORE = ".DS_Store";

    /**
     * Whether centralization is enabled in config.yml.
     */
    private volatile boolean configured;
    /**
     * Whether BlobPlugins should currently read/detach their assets from BlobLib's directory.
     * False while centralization is blocked by conflicts, so stranded assets keep loading
     * from their plugin's directory.
     */
    private volatile boolean active;
    private volatile List<String> lastConflicts = List.of();

    /**
     * Result of a centralize or revert pass.
     *
     * @param moved     The amount of files that were moved
     * @param conflicts Destinations that already existed. Non-empty means nothing was moved
     * @param missing   Tracked files that no longer exist (only on revert)
     */
    public record Result(int moved, @NotNull List<String> conflicts, @NotNull List<String> missing) {
        public boolean blocked() {
            return !conflicts.isEmpty();
        }
    }

    private record Move(@NotNull Path from, @NotNull Path to,
                        @NotNull String plugin, @NotNull DataAssetType assetType,
                        @NotNull String relativePath) {
    }

    /**
     * Whether an asset type takes part in centralization.
     *
     * @param assetType The asset type
     * @return false for LootTables, which only live inside BlobLib
     */
    public static boolean isCentralizable(@NotNull DataAssetType assetType) {
        return assetType != DataAssetType.LOOT_TABLE;
    }

    /**
     * @return Whether 'Settings.Centralize-Assets' is enabled
     */
    public boolean isConfigured() {
        return configured;
    }

    /**
     * @return Whether BlobPlugins' asset directories currently resolve to BlobLib's directory
     */
    public boolean isActive() {
        return active;
    }

    /**
     * @return The destinations that blocked the last centralize pass
     */
    @NotNull
    public List<String> getLastConflicts() {
        return lastConflicts;
    }

    @NotNull
    public Path getIndexPath() {
        return blobLib().getDataFolder().toPath().resolve(INDEX_FILE_NAME);
    }

    /**
     * BlobLib's directory for the given asset type.
     *
     * @param assetType The asset type
     * @return The directory
     */
    @NotNull
    public File getCentralDirectory(@NotNull DataAssetType assetType) {
        return blobLib().getFileManager().getDirectory(assetType);
    }

    /**
     * Runs on every BlobLib load/reload, after config.yml was read.
     * If enabled, moves every asset inside a BlobPlugin's asset directories
     * to BlobLib's directory.
     *
     * @param enabled Whether 'Settings.Centralize-Assets' is enabled
     */
    public synchronized void reload(boolean enabled) {
        Logger logger = blobLib().getLogger();
        this.configured = enabled;
        this.lastConflicts = List.of();
        if (!enabled) {
            // While the index still tracks files, keep resolving to BlobLib's directory until
            // '/bloblib centralization revert' runs, otherwise BlobPlugins would detach fresh copies
            // into their own directories, which would then block the revert.
            this.active = Files.isRegularFile(getIndexPath());
            if (active)
                logger.warning("Asset centralization is disabled but " + INDEX_FILE_NAME +
                        " still tracks centralized assets. They keep loading from plugins/BlobLib. " +
                        "Run '/bloblib centralization revert' to move them back to their plugins.");
            return;
        }
        Result result = centralize();
        if (result.blocked()) {
            this.active = false;
            this.lastConflicts = List.copyOf(result.conflicts());
            logger.severe("Asset centralization is enabled but " + result.conflicts().size() +
                    " file(s) already exist inside plugins/BlobLib. To prevent any issue, NO file was moved " +
                    "and BlobPlugins keep using their own directories until this is solved:\n" +
                    String.join("\n", result.conflicts().stream().map(s -> "  - " + s).toList()));
            return;
        }
        this.active = true;
        if (result.moved() > 0)
            logger.info("Centralized " + result.moved() + " asset file(s) into plugins/BlobLib. " +
                    "BlobLib assets are now meant to be handled inside plugins/BlobLib.");
    }

    /**
     * Records a file that a BlobPlugin just detached into BlobLib's directory,
     * so reverting moves it back to the BlobPlugin.
     * Does nothing if centralization is not active or the file is not inside
     * one of BlobLib's asset directories.
     *
     * @param plugin The BlobPlugin that detached the file
     * @param file   The detached file
     */
    public synchronized void trackDetached(@NotNull BlobPlugin plugin, @NotNull File file) {
        if (!active)
            return;
        Path target = file.toPath().toAbsolutePath().normalize();
        for (DataAssetType assetType : DataAssetType.values()) {
            if (!isCentralizable(assetType))
                continue;
            Path directory = getCentralDirectory(assetType).toPath().toAbsolutePath().normalize();
            if (!target.startsWith(directory) || target.equals(directory))
                continue;
            String relative = relativize(directory, target);
            try {
                CentralizationIndex index = CentralizationIndex.read(getIndexPath());
                if (index.contains(assetType, relative))
                    return;
                index.add(plugin.getName(), assetType, relative, CentralizationIndex.Origin.DETACHED);
                index.save();
            } catch (IOException exception) {
                blobLib().getLogger().severe("Could not track centralized asset " + target + ": " + exception.getMessage());
            }
            return;
        }
    }

    /**
     * Records that a centralized file was replaced by another one in the same asset
     * directory, such as when it is converted between YAML and JSON, so reverting
     * moves the new file back. Does nothing if {@code from} was not tracked.
     *
     * @param from The file that no longer exists
     * @param to   The file that replaced it
     */
    public synchronized void trackRenamed(@NotNull File from, @NotNull File to) {
        if (!Files.isRegularFile(getIndexPath()))
            return;
        Path source = from.toPath().toAbsolutePath().normalize();
        Path target = to.toPath().toAbsolutePath().normalize();
        for (DataAssetType assetType : DataAssetType.values()) {
            if (!isCentralizable(assetType))
                continue;
            Path directory = getCentralDirectory(assetType).toPath().toAbsolutePath().normalize();
            if (!source.startsWith(directory) || !target.startsWith(directory))
                continue;
            try {
                CentralizationIndex index = CentralizationIndex.read(getIndexPath());
                if (index.rename(assetType, relativize(directory, source), relativize(directory, target)))
                    index.save();
            } catch (IOException exception) {
                blobLib().getLogger().severe("Could not track renamed centralized asset " + target + ": " + exception.getMessage());
            }
            return;
        }
    }

    /**
     * Moves every asset inside BlobPlugins' asset directories to BlobLib's directory.
     * All-or-nothing.
     *
     * @return The result
     */
    @NotNull
    private Result centralize() {
        Logger logger = blobLib().getLogger();
        List<Move> moves = new ArrayList<>();
        List<Path> emptiedDirectories = new ArrayList<>();
        List<String> conflicts = new ArrayList<>();
        Set<Path> destinations = new HashSet<>();
        for (BlobPlugin plugin : blobPlugins()) {
            for (DataAssetType assetType : DataAssetType.values()) {
                if (!isCentralizable(assetType))
                    continue;
                Path source = assetDirectory(plugin.getDataFolder(), assetType);
                if (!Files.isDirectory(source))
                    continue;
                Path central = getCentralDirectory(assetType).toPath().toAbsolutePath().normalize();
                if (source.equals(central))
                    continue;
                emptiedDirectories.add(source);
                List<Path> files;
                try {
                    files = listFiles(source);
                } catch (IOException exception) {
                    logger.severe("Could not read " + source + ": " + exception.getMessage());
                    return new Result(0, List.of(source.toString()), List.of());
                }
                for (Path file : files) {
                    String relative = relativize(source, file);
                    Path destination = central.resolve(relative).normalize();
                    if (Files.exists(destination) || !destinations.add(destination)) {
                        conflicts.add(file + " -> " + destination);
                        continue;
                    }
                    moves.add(new Move(file, destination, plugin.getName(), assetType, relative));
                }
            }
        }
        if (!conflicts.isEmpty())
            return new Result(0, conflicts, List.of());
        if (moves.isEmpty()) {
            emptiedDirectories.forEach(AssetCentralizer::deleteEmptyTree);
            return new Result(0, List.of(), List.of());
        }
        CentralizationIndex index;
        try {
            index = CentralizationIndex.read(getIndexPath());
        } catch (IOException exception) {
            logger.severe("Could not read " + INDEX_FILE_NAME + ", nothing was centralized: " + exception.getMessage());
            return new Result(0, List.of(getIndexPath().toString()), List.of());
        }
        List<Move> done = execute(moves, logger);
        if (done == null)
            return new Result(0, List.of("I/O failure while moving, every move was rolled back"), List.of());
        for (Move move : done)
            index.add(move.plugin(), move.assetType(), move.relativePath(), CentralizationIndex.Origin.MOVED);
        try {
            index.save();
        } catch (IOException exception) {
            logger.severe("Assets were centralized but " + INDEX_FILE_NAME + " could not be saved, rolling back: " + exception.getMessage());
            rollback(done, logger);
            return new Result(0, List.of(getIndexPath().toString()), List.of());
        }
        emptiedDirectories.forEach(AssetCentralizer::deleteEmptyTree);
        return new Result(done.size(), List.of(), List.of());
    }

    /**
     * Moves every tracked file back to the BlobPlugin directory it belongs to.
     * Requires centralization to be disabled. All-or-nothing: if a file already
     * exists at its original location, nothing is moved.
     * Files a server admin created directly inside BlobLib's directory are not tracked,
     * so they stay inside BlobLib.
     *
     * @return The result
     * @throws IllegalStateException If centralization is still enabled
     */
    @NotNull
    public synchronized Result revert() {
        if (configured)
            throw new IllegalStateException("Centralization is still enabled");
        Logger logger = blobLib().getLogger();
        CentralizationIndex index;
        try {
            index = CentralizationIndex.read(getIndexPath());
        } catch (IOException exception) {
            logger.severe("Could not read " + INDEX_FILE_NAME + ": " + exception.getMessage());
            return new Result(0, List.of(getIndexPath().toString()), List.of());
        }
        List<Move> moves = new ArrayList<>();
        List<String> conflicts = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        List<CentralizationIndex.Entry> missingEntries = new ArrayList<>();
        for (CentralizationIndex.Entry entry : index.entries()) {
            Path central = getCentralDirectory(entry.assetType()).toPath().toAbsolutePath().normalize();
            Path source = central.resolve(entry.path()).normalize();
            Path destination = assetDirectory(pluginDataFolder(entry.plugin()), entry.assetType())
                    .resolve(entry.path()).normalize();
            if (!source.startsWith(central) || !Files.isRegularFile(source)) {
                missing.add(source.toString());
                missingEntries.add(entry);
                continue;
            }
            if (Files.exists(destination)) {
                conflicts.add(source + " -> " + destination);
                continue;
            }
            moves.add(new Move(source, destination, entry.plugin(), entry.assetType(), entry.path()));
        }
        if (!conflicts.isEmpty())
            return new Result(0, conflicts, missing);
        List<Move> done = execute(moves, logger);
        if (done == null)
            return new Result(0, List.of("I/O failure while moving, every move was rolled back"), missing);
        for (Move move : done)
            index.remove(new CentralizationIndex.Entry(move.plugin(), move.assetType(), move.relativePath(),
                    CentralizationIndex.Origin.MOVED, ""));
        missingEntries.forEach(index::remove);
        try {
            index.save();
        } catch (IOException exception) {
            logger.severe("Assets were reverted but " + INDEX_FILE_NAME + " could not be updated: " + exception.getMessage());
        }
        for (Move move : done) {
            Path central = getCentralDirectory(move.assetType()).toPath().toAbsolutePath().normalize();
            deleteEmptyParents(move.from().getParent(), central);
        }
        this.active = !index.isEmpty();
        return new Result(done.size(), List.of(), missing);
    }

    /**
     * Executes the moves, rolling back every successful one if any fails.
     *
     * @return The moves done, or null if it failed and was rolled back
     */
    @Nullable
    private static List<Move> execute(@NotNull List<Move> moves, @NotNull Logger logger) {
        List<Move> done = new ArrayList<>();
        for (Move move : moves) {
            try {
                Path parent = move.to().getParent();
                if (parent != null)
                    Files.createDirectories(parent);
                Files.move(move.from(), move.to());
                done.add(move);
            } catch (IOException exception) {
                logger.severe("Could not move " + move.from() + " to " + move.to() + ": " + exception.getMessage() +
                        "\nRolling back " + done.size() + " move(s)");
                rollback(done, logger);
                return null;
            }
        }
        return done;
    }

    private static void rollback(@NotNull List<Move> done, @NotNull Logger logger) {
        List<Move> reversed = new ArrayList<>(done);
        Collections.reverse(reversed);
        for (Move move : reversed) {
            try {
                Path parent = move.from().getParent();
                if (parent != null)
                    Files.createDirectories(parent);
                Files.move(move.to(), move.from());
            } catch (IOException exception) {
                logger.severe("Could not roll back " + move.to() + " to " + move.from() + ": " + exception.getMessage());
            }
        }
    }

    @NotNull
    private static List<Path> listFiles(@NotNull Path directory) throws IOException {
        try (Stream<Path> stream = Files.walk(directory)) {
            return stream.filter(Files::isRegularFile)
                    .filter(path -> !path.getFileName().toString().equals(DS_STORE))
                    .map(path -> path.toAbsolutePath().normalize())
                    .toList();
        }
    }

    /**
     * Deletes a directory tree if it holds no file other than '.DS_Store'.
     */
    private static void deleteEmptyTree(@NotNull Path directory) {
        try (Stream<Path> stream = Files.walk(directory)) {
            List<Path> paths = stream.sorted((a, b) -> b.getNameCount() - a.getNameCount()).toList();
            for (Path path : paths) {
                if (Files.isRegularFile(path) && !path.getFileName().toString().equals(DS_STORE))
                    return;
            }
            for (Path path : paths)
                Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    /**
     * Deletes empty directories from 'directory' up to, but excluding, 'stop'.
     */
    private static void deleteEmptyParents(@Nullable Path directory, @NotNull Path stop) {
        while (directory != null && directory.startsWith(stop) && !directory.equals(stop)) {
            try (Stream<Path> stream = Files.list(directory)) {
                if (stream.findAny().isPresent())
                    return;
            } catch (IOException exception) {
                return;
            }
            try {
                Files.delete(directory);
            } catch (IOException exception) {
                return;
            }
            directory = directory.getParent();
        }
    }

    @NotNull
    private static String relativize(@NotNull Path base, @NotNull Path file) {
        return base.relativize(file).toString().replace(File.separatorChar, '/');
    }

    @NotNull
    private static Path assetDirectory(@NotNull File dataFolder, @NotNull DataAssetType assetType) {
        String directoryName = assetType.getDirectoryPath().replace(File.separator, "");
        return dataFolder.toPath().resolve(directoryName).toAbsolutePath().normalize();
    }

    @NotNull
    private static File pluginDataFolder(@NotNull String pluginName) {
        @Nullable Plugin plugin = Bukkit.getPluginManager().getPlugin(pluginName);
        if (plugin != null)
            return plugin.getDataFolder();
        return new File(blobLib().getDataFolder().getParentFile(), pluginName);
    }

    /**
     * Every installed BlobPlugin, enabled or not. BlobLib loads at STARTUP,
     * so on its first load BlobPlugins are loaded but not yet enabled.
     */
    @NotNull
    private static List<BlobPlugin> blobPlugins() {
        List<BlobPlugin> list = new ArrayList<>();
        for (Plugin plugin : Bukkit.getPluginManager().getPlugins()) {
            if (plugin instanceof BlobPlugin blobPlugin)
                list.add(blobPlugin);
        }
        return list;
    }

    @NotNull
    private static BlobLib blobLib() {
        return BlobLib.getInstance();
    }
}

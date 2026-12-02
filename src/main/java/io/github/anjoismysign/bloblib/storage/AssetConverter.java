package io.github.anjoismysign.bloblib.storage;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.domain.DataAssetType;
import io.github.anjoismysign.bloblib.manager.BlobPlugin;
import io.github.anjoismysign.bloblib.manager.IManagerDirector;
import io.github.anjoismysign.bloblib.storage.centralization.AssetCentralizer;
import io.github.anjoismysign.holoworld.format.AssetFormat;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Converts every data asset file between YAML and JSON: BlobLib's assets, every
 * BlobPlugin's assets, and the custom assets of
 * {@link io.github.anjoismysign.bloblib.manager.PluginManager#addAssetManager},
 * {@link io.github.anjoismysign.bloblib.manager.PluginManager#addGeneratorManager} and
 * {@link io.github.anjoismysign.bloblib.manager.PluginManager#addIdentityManager}.
 * LootTables are always JSON and are left alone.
 * <p>
 * Each file is converted with {@link AssetFormat#convert}, which keeps value types
 * and deletes the original. A file whose converted name already exists is skipped
 * and reported, so no asset is ever loaded twice.
 */
public enum AssetConverter {
    INSTANCE;

    /**
     * @param converted The number of files converted
     * @param skipped   Files left as they were because their converted name already exists
     * @param failed    Files that could not be converted, with the reason
     */
    public record Result(int converted,
                         @NotNull List<String> skipped,
                         @NotNull List<String> failed) {
    }

    /**
     * Gets every directory holding data assets, without duplicates
     * (a centralized BlobPlugin shares BlobLib's directories).
     *
     * @return The directories, keyed by their normalized path
     */
    @NotNull
    public List<File> directories() {
        Map<Path, File> directories = new LinkedHashMap<>();
        BlobLib blobLib = BlobLib.getInstance();
        for (DataAssetType assetType : DataAssetType.values()) {
            if (assetType == DataAssetType.LOOT_TABLE)
                continue;
            add(directories, blobLib.getFileManager().getDirectory(assetType));
            for (BlobPlugin plugin : blobLib.getPluginManager().values()) {
                @Nullable IManagerDirector director = plugin.getManagerDirector();
                if (director == null || director.getFileManager() == null)
                    continue;
                add(directories, director.getFileManager().getDirectory(assetType));
            }
        }
        blobLib.getPluginManager().getCustomAssetDirectories().forEach(directory -> add(directories, directory));
        return new ArrayList<>(directories.values());
    }

    private static void add(@NotNull Map<Path, File> directories,
                            @Nullable File directory) {
        if (directory == null)
            return;
        directories.putIfAbsent(directory.toPath().toAbsolutePath().normalize(), directory);
    }

    /**
     * Converts every asset file that is not in {@code target}. Assets are not
     * reloaded: call {@link BlobLib#reload()} afterwards.
     *
     * @param target The format to convert to
     * @return The result
     */
    @NotNull
    public Result convert(@NotNull AssetFormat target) {
        Set<Path> files = new LinkedHashSet<>();
        for (File directory : directories()) {
            Path root = directory.toPath();
            if (!Files.isDirectory(root))
                continue;
            try (Stream<Path> stream = Files.walk(root)) {
                stream.filter(Files::isRegularFile)
                        .filter(path -> {
                            @Nullable AssetFormat format = AssetFormat.of(path.toFile());
                            return format != null && format != target;
                        })
                        .forEach(files::add);
            } catch (IOException exception) {
                BlobLib.getInstance().getLogger().severe("Could not list " + root + ": " + exception.getMessage());
            }
        }
        int converted = 0;
        List<String> skipped = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        for (Path path : files) {
            File source = path.toFile();
            File destination = new File(source.getParentFile(), AssetFormat.identifier(source) + target.extension());
            if (destination.exists()) {
                skipped.add(source + " (" + destination.getName() + " already exists)");
                continue;
            }
            try {
                File result = AssetFormat.convert(source, target);
                AssetCentralizer.INSTANCE.trackRenamed(source, result);
                converted++;
            } catch (Exception exception) {
                failed.add(source + ": " + exception.getMessage());
            }
        }
        return new Result(converted, skipped, failed);
    }
}

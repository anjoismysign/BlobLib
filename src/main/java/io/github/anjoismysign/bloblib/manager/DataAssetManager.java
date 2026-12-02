package io.github.anjoismysign.bloblib.manager;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.domain.DataAssetType;
import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.storage.AssetFiles;
import io.github.anjoismysign.bloblib.storage.centralization.LoadedFileRegistry;
import io.github.anjoismysign.holoworld.asset.DataAsset;
import org.apache.commons.io.FilenameUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class DataAssetManager<T extends DataAsset> implements BlobLibDataAssetManager<T> {
    private final File assetDirectory;
    private final BiFunction<ConfigurationSection, String, T> readFunction;
    private final DataAssetType type;
    private final Predicate<ConfigurationSection> filter;

    private final BlobLib plugin;
    private final Logger logger;
    private final LoadedFileRegistry loadedFiles = new LoadedFileRegistry();
    private Map<String, Set<String>> pluginAssets;
    private Map<String, List<String>> duplicates;
    private Map<String, String> keyFirstFile;
    private Map<String, T> assets;

    /**
     * Creates a new instance of the DataAssetManager
     *
     * @param assetDirectory The directory where the assets are located
     * @param readFunction   The function that will read the assets
     * @param type           The type of the asset
     * @param filter         The filter that if true will load the asset.
     *                       Think of it as checks that once met, the ConfigurationSection
     *                       is considered from an asset.
     * @param <T>            The type of the asset
     * @return The new instance of the DataAssetManager
     */
    public static <T extends DataAsset> DataAssetManager<T> of(@NotNull File assetDirectory,
                                                               @NotNull BiFunction<ConfigurationSection, String, T> readFunction,
                                                               @NotNull DataAssetType type,
                                                               @NotNull Predicate<ConfigurationSection> filter) {
        Objects.requireNonNull(assetDirectory, "Asset directory cannot be null");
        Objects.requireNonNull(readFunction, "Read function cannot be null");
        Objects.requireNonNull(type, "Data asset type cannot be null");
        Objects.requireNonNull(filter, "Filter cannot be null");
        if (!assetDirectory.isDirectory()) {
            assetDirectory.mkdirs();
        }
        return new DataAssetManager<>(assetDirectory,
                readFunction, type, filter);
    }

    private DataAssetManager(@NotNull File assetDirectory,
                             @NotNull BiFunction<ConfigurationSection, String, T> readFunction,
                             @NotNull DataAssetType type,
                             @NotNull Predicate<ConfigurationSection> filter) {
        this.plugin = BlobLib.getInstance();
        this.logger = plugin.getLogger();
        this.assetDirectory = assetDirectory;
        this.readFunction = readFunction;
        this.type = type;
        this.filter = filter;
    }

    public void reload() {
        assets = new HashMap<>();
        pluginAssets = new HashMap<>();
        duplicates = new HashMap<>();
        keyFirstFile = new HashMap<>();
        loadedFiles.clear();
        loadFiles(assetDirectory, null);
        duplicates.forEach((identifier, paths) -> logger
                .warning("Duplicate " + type.name() + ": '" + identifier + "' (found " + paths.size() + " instances)\n" +
                        paths.stream().map(p -> "  - " + p).collect(Collectors.joining("\n"))));
    }

    public void reload(BlobPlugin plugin, IManagerDirector director) {
        String pluginName = plugin.getName();
        if (pluginAssets.containsKey(pluginName))
            throw new IllegalArgumentException("Plugin '" + pluginName + "' has already been loaded");
        pluginAssets.put(pluginName, new HashSet<>());
        duplicates.clear();
        File directory = director.getFileManager().getDirectory(type);
        if (directory == null)
            throw new NullPointerException("Directory for " + type.name() + " is null");
        loadFiles(directory, pluginName);
        duplicates.forEach((identifier, paths) -> plugin.getLogger()
                .warning("Duplicate " + type.name() + ": '" + identifier + "' (found " + paths.size() + " instances)\n" +
                        paths.stream().map(p -> "  - " + p).collect(Collectors.joining("\n"))));
    }

    public void unload(BlobPlugin plugin) {
        String pluginName = plugin.getName();
        this.pluginAssets.remove(pluginName);
        loadedFiles.release(pluginName);
    }

    private void loadFiles(File directory, @Nullable String pluginName) {
        @Nullable File[] listOfFiles = directory.listFiles();
        if (listOfFiles == null)
            return;
        for (File file : listOfFiles) {
            if (file.isFile()) {
                if (file.getName().equals(".DS_Store"))
                    continue;
                if (!loadedFiles.claim(file, pluginName))
                    continue;
                try {
                    loadYamlConfiguration(file);
                } catch (ConfigurationFieldException exception) {
                    plugin.getLogger().severe(exception.getMessage() + "\nAt: " + file.getPath());
                    continue;
                } catch (Throwable throwable) {
                    throwable.printStackTrace();
                    continue;
                }
            }
            if (file.isDirectory())
                loadFiles(file, pluginName);
        }
    }

    private void loadYamlConfiguration(File file) {
        String fileName = FilenameUtils.removeExtension(file.getName());
        String filePath = file.getPath();
        YamlConfiguration yamlConfiguration = AssetFiles.loadCached(file);
        if (filter.test(yamlConfiguration)) {
            try {
                T asset = readFunction.apply(yamlConfiguration, fileName);
                if (asset == null)
                    return;
                addOrCreate(asset, fileName, filePath);
            } catch (Throwable throwable) {
                BlobLib.getInstance().getLogger().severe("At: " + filePath);
                throwable.printStackTrace();
            }
            return;
        }
        yamlConfiguration.getKeys(true).forEach(reference -> {
            if (!yamlConfiguration.isConfigurationSection(reference))
                return;
            ConfigurationSection section = yamlConfiguration.getConfigurationSection(reference);
            if (!filter.test(section))
                return;
            try {
                T asset = readFunction.apply(section, reference);
                addOrCreate(asset, reference, filePath);
            } catch (Throwable throwable) {
                BlobLib.getInstance().getLogger().severe("At: " + filePath);
                throwable.printStackTrace();
            }
        });
    }

    private void loadYamlConfiguration(File file, BlobPlugin plugin) {
        String fileName = FilenameUtils.removeExtension(file.getName());
        String filePath = file.getPath();
        YamlConfiguration yamlConfiguration = AssetFiles.loadCached(file);
        if (filter.test(yamlConfiguration)) {
            try {
                T asset = readFunction.apply(yamlConfiguration, fileName);
                if (asset == null)
                    return;
                addOrCreate(asset, fileName, filePath);
                pluginAssets.get(plugin.getName()).add(fileName);
            } catch (Throwable throwable) {
                BlobLib.getInstance().getLogger().severe("At: " + filePath);
                throwable.printStackTrace();
            }
            return;
        }
        yamlConfiguration.getKeys(true).forEach(reference -> {
            if (!yamlConfiguration.isConfigurationSection(reference))
                return;
            ConfigurationSection section = yamlConfiguration.getConfigurationSection(reference);
            if (!filter.test(section))
                return;
            try {
                T asset = readFunction.apply(section, reference);
                addOrCreate(asset, reference, filePath);
                pluginAssets.get(plugin.getName()).add(reference);
            } catch (Throwable throwable) {
                BlobLib.getInstance().getLogger().severe("At: " + filePath);
                throwable.printStackTrace();
            }
        });
    }

    private boolean addOrCreate(T asset, String reference, String filePath) {
        if (assets.containsKey(reference)) {
            addDuplicate(reference, filePath);
            return false;
        }
        assets.put(reference, asset);
        keyFirstFile.put(reference, filePath);
        return true;
    }

    public void continueLoadingAssets(BlobPlugin plugin, boolean warnDuplicates, File... files) {
        duplicates.clear();
        for (File file : files) {
            if (!loadedFiles.claim(file, plugin.getName()))
                continue;
            loadYamlConfiguration(file, plugin);
        }
        if (warnDuplicates)
            duplicates.forEach((identifier, paths) -> plugin.getLogger()
                    .warning("Duplicate " + type.name() + ": '" + identifier + "' (found " + paths.size() + " instances)\n" +
                            paths.stream().map(p -> "  - " + p).collect(Collectors.joining("\n"))));
    }

    private void addDuplicate(String identifier, String filePath) {
        duplicates.computeIfAbsent(identifier, k -> {
            List<String> list = new ArrayList<>();
            list.add(keyFirstFile.getOrDefault(k, "unknown"));
            return list;
        }).add(filePath);
    }

    @Nullable
    public T getAsset(@NotNull String identifier) {
        Objects.requireNonNull(identifier);
        return assets.get(identifier);
    }

    @NotNull
    public List<T> getAssets() {
        return assets.values().stream().toList();
    }

    @NotNull
    public Map<String, T> mapAssets() {
        return Map.copyOf(assets);
    }
}

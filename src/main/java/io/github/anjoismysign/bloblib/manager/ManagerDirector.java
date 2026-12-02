package io.github.anjoismysign.bloblib.manager;

import io.github.anjoismysign.aesthetic.DirectoryAssistant;
import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.currency.Currency;
import io.github.anjoismysign.bloblib.currency.EconomyFactory;
import io.github.anjoismysign.bloblib.domain.BlobObject;
import io.github.anjoismysign.bloblib.domain.DataAssetType;
import io.github.anjoismysign.bloblib.exception.KeySharingException;
import io.github.anjoismysign.bloblib.placeholderapi.BlobPHExpansion;
import io.github.anjoismysign.bloblib.placeholderapi.PHExpansion;
import io.github.anjoismysign.bloblib.proxy.BlobProxifier;
import io.github.anjoismysign.bloblib.scheduler.BukkitPluginOperator;
import io.github.anjoismysign.bloblib.storage.BlobFileManager;
import io.github.anjoismysign.bloblib.storage.FileDetachment;
import io.github.anjoismysign.bloblib.storage.IFileManager;
import io.github.anjoismysign.bloblib.storage.centralization.AssetCentralizer;
import io.github.anjoismysign.bloblib.utility.ResourceUtil;
import net.lingala.zip4j.ZipFile;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;
import io.github.anjoismysign.bloblib.storage.AssetFiles;

public abstract class ManagerDirector implements IManagerDirector {
    private final BlobPlugin plugin;
    private final HashMap<String, Manager> managers;
    private final ChatListenerManager chatListenerManager;
    private final SelectorListenerManager selectorListenerManager;
    private final SelPosListenerManager positionListenerManager;
    private final DropListenerManager dropListenerManager;
    private final BlobFileManager blobFileManager;
    private final BukkitPluginOperator pluginOperator;
    private final IFileManager proxiedFileManager;
    private final Map<String, NamespacedKey> namespacedKeys;

    /**
     * Constructs a new ManagerDirector.
     *
     * @param plugin The BlobPlugin
     */
    public ManagerDirector(BlobPlugin plugin) {
        this.plugin = plugin;
        this.namespacedKeys = new HashMap<>();
        reloadNamespacedKeys();
        this.pluginOperator = () -> plugin;
        this.blobFileManager = new BlobFileManager(this,
                "plugins" + File.separator + plugin.getName(),
                plugin);
        this.proxiedFileManager = BlobProxifier.PROXY(blobFileManager);
        chatListenerManager = BlobLib.getInstance().getChatManager();
        selectorListenerManager = BlobLib.getInstance().getSelectorManager();
        positionListenerManager = BlobLib.getInstance().getPositionManager();
        dropListenerManager = BlobLib.getInstance().getDropListenerManager();
        managers = new HashMap<>();
        plugin.registerToBlobLib(this);
    }

    /**
     * Will proxy this ManagerDirector to a new instance of ManagerDirector.
     *
     * @return The proxied ManagerDirector
     */
    public IManagerDirector proxy() {
        return BlobProxifier.PROXY(this);
    }

    /**
     * Will get the BukkitPluginOperator of the plugin.
     *
     * @return The BukkitPluginOperator
     */
    public BukkitPluginOperator getPluginOperator() {
        return pluginOperator;
    }

    /**
     * Adds a manager to the director.
     *
     * @param key     The key of the manager
     * @param manager The manager
     */
    public void addManager(String key, Manager manager) {
        managers.put(key, manager);
    }

    /**
     * Adds an object director to the director.
     *
     * @param objectName              The name of the object
     * @param readFunction            The function that reads the file
     * @param hasObjectBuilderManager Whether the object director will implement object builder manager
     * @param <T>                     The type of the object
     */
    public <T extends BlobObject> void addDirector(String objectName,
                                                   Function<File, T> readFunction,
                                                   boolean hasObjectBuilderManager) {
        ObjectDirectorData directorData =
                ObjectDirectorData.simple(getRealFileManager(), objectName);
        addManager(objectName + "Director",
                new ObjectDirector<>(this,
                        directorData, readFunction, hasObjectBuilderManager));
    }

    /**
     * Adds a currency director to the director.
     *
     * @param objectName The name of the object
     */
    public void addCurrencyDirector(String objectName) {
        addManager(objectName + "Director",
                EconomyFactory.CURRENCY_DIRECTOR(this, objectName));
    }

    /**
     * Will instantiate a BlobPHExpansion and still allow calling
     * methods on it.
     * The consumer receives a {@link PHExpansion} instead of a {@link BlobPHExpansion}
     * so that callers' lambdas don't load PlaceholderAPI classes when it's not installed.
     *
     * @param consumer   The consumer that will consume the expansion
     */
    public void instantiateBlobPHExpansion(Consumer<PHExpansion> consumer) {
        if (!isPlaceholderAPIEnabled()) {
            getPlugin().getLogger().warning("PlaceholderAPI not found, not instantiating PlaceholderAPI expansion for " + getPlugin().getName());
            return;
        }
        BlobPHExpansion expansion = new BlobPHExpansion(getPlugin());
        consumer.accept(expansion);
    }

    /**
     * Checks whether PlaceholderAPI is enabled.
     *
     * @return Whether PlaceholderAPI is enabled.
     */
    public boolean isPlaceholderAPIEnabled() {
        return Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
    }

    /**
     * Adds an object director to the director.
     * This method assumes that the object director will implement object builder manager.
     *
     * @param objectName   The name of the object
     * @param readFunction The function that reads the file
     * @param <T>          The type of the object
     */
    public <T extends BlobObject> void addDirector(String objectName,
                                                   Function<File, T> readFunction) {
        addDirector(objectName, readFunction, true);
    }

    /**
     * Logic that should run whenever reloading the plugin.
     */
    public void reload() {
    }

    /**
     * Will retrieve a manager by providing a String 'key'.
     *
     * @param key the key of the manager
     * @return The Manager that corresponds to the key
     */
    public Manager getManager(String key) {
        return managers.get(key);
    }

    /**
     * Will retrieve a manager by providing a String 'key'.
     *
     * @param key   the key of the manager
     * @param clazz The class of the object
     * @param <T>   The type of the object
     * @return The Manager that corresponds to the key
     */
    @SuppressWarnings("unchecked")
    public <T extends Manager> T getManager(String key, Class<T> clazz) {
        return (T) getManager(key);
    }

    /**
     * Will retrieve an object director by providing a String 'key'.
     * The key must end with 'Director'
     *
     * @param key   the key of the manager
     * @param clazz The class of the object
     * @param <T>   The type of the object
     * @return The ObjectDirector that corresponds to the key
     */
    @SuppressWarnings("unchecked")
    public <T extends BlobObject> ObjectDirector<T> getDirector(String key,
                                                                Class<T> clazz) {
        return (ObjectDirector<T>) getManager(key + "Director");
    }

    /**
     * Will retrieve a currency director by providing a String 'objectName'.
     *
     * @param objectName The name of the object
     * @return The ObjectDirector that corresponds to the key
     */
    public ObjectDirector<Currency> getCurrencyDirector(String objectName) {
        return getDirector(objectName, Currency.class);
    }

    /**
     * Logic that should run when plugin is unloading.
     */
    public void unload() {
    }

    /**
     * Logic that should run after the world has been loaded.
     * Called synchronously.
     */
    public void postWorld() {
    }

    /**
     * Will reload ManagerDirector's defaults and do reload logic.
     */
    public void reloadAll() {
        reloadNamespacedKeys();
        reload();
    }

    public IFileManager getFileManager() {
        return proxiedFileManager;
    }

    // a ManagerDirector can override this method and do their own logic
    public boolean isReloading() {
        return false;
    }

    public void realUnload() {
        unload();
    }

    /**
     * @return The ChatListenerManager that the director manages.
     */
    public ChatListenerManager getChatListenerManager() {
        return chatListenerManager;
    }

    /**
     * @return The SelectorListenerManager that the director manages.
     */
    public SelectorListenerManager getSelectorManager() {
        return selectorListenerManager;
    }

    /**
     * @return The SelectPositionListenerManager that the director manages.
     */
    public SelPosListenerManager getPositionListenerManager() {
        return positionListenerManager;
    }

    /**
     * @return The DropListenerManager that the director manages.
     */
    public DropListenerManager getDropListenerManager() {
        return dropListenerManager;
    }

    /**
     * @return The BlobFileManager that the director manages.
     */
    public BlobFileManager getRealFileManager() {
        return blobFileManager;
    }

    /**
     * @return The BlobPlugin that this director belongs.
     */
    public BlobPlugin getPlugin() {
        return plugin;
    }

    /**
     * Will detach an embedded file/asset from the plugin jar to
     * the corresponding directory.
     * If file extension is '.yml', it won't replace the file if it already exists.
     * If file does not exist, it will create it and then copy the
     * embedded file/asset to it.
     * Allows custom output directory based on fileName.
     * "detachAsset("es_es/lang.yml", false, new File("plugins"))"
     * Would detach the file to "plugins/es_es/lang.yml".
     *
     * @param fileName The name of the file to detach. Needs to include the extension.
     * @param debug    Whether to print debug messages
     * @param path     The path to the directory
     * @return The ManagerDirector instance for method chaining
     */
    public FileDetachment detachAsset(String fileName, boolean debug, File path) {
        Logger logger = getPlugin().getLogger();
        String[] split = fileName.split("/");
        String original = fileName;
        if (split.length > 1) {
            String end = split[split.length - 1];
            path = new File(path + "/" + fileName.replace(end, ""));
            fileName = end;
        }
        File file = AssetFiles.existing(new File(path + "/" + fileName));
        boolean successful = false;
        String extension = FilenameUtils.getExtension(fileName);
        boolean isFresh = !file.exists();
        if (extension.equals("yml")) {
            blobFileManager.updateYAML(file, original);
        } else {
            if (!file.exists()) {
                successful = true;
            }
            ResourceUtil.moveResource(file, plugin.getResource(original));
        }
        if (debug && successful) {
            logger.info(" asset " + original + " successfully detached");
        }
        if (isFresh && file.exists())
            AssetCentralizer.INSTANCE.trackDetached(plugin, file);
        return new FileDetachment(file, isFresh);
    }

    private String[] addYml(String... fileNames) {
        for (int i = 0; i < fileNames.length; i++) {
            fileNames[i] = fileNames[i] + ".yml";
        }
        return fileNames;
    }

    private String[] addJson(String... fileNames) {
        for (int i = 0; i < fileNames.length; i++) {
            if (!fileNames[i].endsWith(".json"))
                fileNames[i] = fileNames[i] + ".json";
        }
        return fileNames;
    }

    private File[] freshFiles(boolean debug, File path, String... fileNames) {
        List<File> files = new ArrayList<>();
        for (String fileName : fileNames) {
            FileDetachment detachment = detachAsset(fileName, debug, path);
            if (detachment.isFresh()) {
                files.add(detachment.file());
            }
        }
        return files.toArray(new File[0]);
    }

    /**
     * Will detach all MetaInventories provided.
     * If they already exist, they won't be replaced.
     *
     * @param debug     Whether to print debug messages
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerMetaBlobInventory(boolean debug, String... fileNames) {
        String[] yaml = addYml(fileNames);
        File[] freshFiles = freshFiles(debug, getRealFileManager().getDirectory(DataAssetType.META_BLOB_INVENTORY), yaml);
        InventoryManager.continueLoadingMetaInventories(plugin, freshFiles);
        if (debug) {
            getPlugin().getLogger().info(" inventory asset " + Arrays.toString(fileNames) + " successfully registered");
        }
        return this;
    }

    /**
     * Will detach all MetaInventories provided.
     * If they already exist, they won't be replaced.
     * It won't print debug messages.
     *
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerMetaBlobInventory(String... fileNames) {
        return registerMetaBlobInventory(false, fileNames);
    }

    /**
     * Will detach all BlobInventories provided.
     * If they already exist, they won't be replaced.
     *
     * @param debug     Whether to print debug messages
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerBlobInventory(boolean debug, String... fileNames) {
        String[] yaml = addYml(fileNames);
        File[] freshFiles = freshFiles(debug, getRealFileManager().getDirectory(DataAssetType.BLOB_INVENTORY), yaml);
        InventoryManager.continueLoadingBlobInventories(plugin, freshFiles);
        if (debug) {
            getPlugin().getLogger().info(" inventory asset " + Arrays.toString(fileNames) + ".yml successfully registered");
        }
        return this;
    }

    /**
     * Will detach all BlobInventories provided.
     * If they already exist, they won't be replaced.
     * It won't print debug messages.
     *
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerBlobInventory(String... fileNames) {
        return registerBlobInventory(false, fileNames);
    }

    /**
     * Will detach all BlobMessages provided.
     * If they already exist, they won't be replaced.
     *
     * @param debug     Whether to print debug messages
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerBlobMessage(boolean debug, String... fileNames) {
        String[] yaml = addYml(fileNames);
        File[] freshFiles = freshFiles(debug, getRealFileManager().getDirectory(DataAssetType.BLOB_MESSAGE), yaml);
        BlobLib.getInstance().getMessageManager().continueLoadingAssets(plugin, true, freshFiles);
        if (debug) {
            getPlugin().getLogger().info(" message asset " + Arrays.toString(fileNames) + " successfully registered");
        }
        return this;
    }

    /**
     * Will detach all BlobMessages provided.
     * If they already exist, they won't be replaced.
     * It won't print debug messages.
     *
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerBlobMessage(String... fileNames) {
        return registerBlobMessage(false, fileNames);
    }

    /**
     * Will detach all BlobSounds provided.
     * If they already exist, they won't be replaced.
     *
     * @param debug     Whether to print debug messages
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerBlobSound(boolean debug, String... fileNames) {
        String[] yaml = addYml(fileNames);
        File[] freshFiles = freshFiles(debug, getRealFileManager().getDirectory(DataAssetType.BLOB_SOUND), yaml);
        BlobLib.getInstance().getSoundManager().continueLoadingAssets(plugin, true, freshFiles);
        if (debug) {
            getPlugin().getLogger().info(" sound asset " + Arrays.toString(fileNames) + " successfully registered");
        }
        return this;
    }

    /**
     * Will detach all BlobSounds provided.
     * If they already exist, they won't be replaced.
     * It won't print debug messages.
     *
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerBlobSound(String... fileNames) {
        return registerBlobSound(false, fileNames);
    }

    /**
     * Will detach all TranslatableBlocks provided.
     * If they already exist, they won't be replaced.
     *
     * @param debug     Whether to print debug messages
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTranslatableBlock(boolean debug, String... fileNames) {
        String[] yaml = addYml(fileNames);
        File[] freshFiles = freshFiles(debug, getRealFileManager().getDirectory(DataAssetType.TRANSLATABLE_BLOCK), yaml);
        BlobLib.getInstance().getTranslatableBlockManager().continueLoadingAssets(plugin, true, freshFiles);
        if (debug) {
            getPlugin().getLogger().info(" translatable block asset " + Arrays.toString(fileNames) + " successfully registered");
        }
        return this;
    }

    /**
     * Will detach all TranslatableBlocks provided.
     * If they already exist, they won't be replaced.
     * It won't print debug messages.
     *
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTranslatableBlock(String... fileNames) {
        return registerTranslatableBlock(false, fileNames);
    }

    /**
     * Will detach all TranslatableSnippets provided.
     * If they already exist, they won't be replaced.
     *
     * @param debug     Whether to print debug messages
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTranslatableSnippet(boolean debug, String... fileNames) {
        String[] yaml = addYml(fileNames);
        File[] freshFiles = freshFiles(debug, getRealFileManager().getDirectory(DataAssetType.TRANSLATABLE_SNIPPET), yaml);
        BlobLib.getInstance().getTranslatableSnippetManager().continueLoadingAssets(plugin, true, freshFiles);
        if (debug) {
            getPlugin().getLogger().info(" translatable block asset " + Arrays.toString(fileNames) + " successfully registered");
        }
        return this;
    }

    /**
     * Will detach all TranslatableSnippets provided.
     * If they already exist, they won't be replaced.
     * It won't print debug messages.
     *
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTranslatableSnippet(String... fileNames) {
        return registerTranslatableSnippet(false, fileNames);
    }

    /**
     * Will detach all TranslatableItems provided.
     *
     * @param debug     Whether to print debug messages
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTranslatableItem(boolean debug, String... fileNames) {
        String[] yaml = addYml(fileNames);
        File[] freshFiles = freshFiles(debug, getRealFileManager().getDirectory(DataAssetType.TRANSLATABLE_ITEM), yaml);
        BlobLib.getInstance().getTranslatableItemManager().continueLoadingAssets(plugin, true, freshFiles);
        if (debug) {
            getPlugin().getLogger().info(" translatable item asset " + Arrays.toString(fileNames) + " successfully registered");
        }
        return this;
    }

    /**
     * Will detach all TranslatableItems provided.
     *
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTranslatableItem(String... fileNames) {
        return registerTranslatableItem(false, fileNames);
    }

    /**
     * Will detach all TagSets provided.
     *
     * @param debug     Whether to print debug messages
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTagSet(boolean debug, String... fileNames) {
        String[] yaml = addYml(fileNames);
        File[] freshFiles = freshFiles(debug, getRealFileManager().getDirectory(DataAssetType.TAG_SET), yaml);
        BlobLib.getInstance().getTagSetManager().continueLoadingAssets(plugin, true, freshFiles);
        if (debug) {
            getPlugin().getLogger().info(" tag set asset " + Arrays.toString(fileNames) + " successfully registered");
        }
        return this;
    }

    /**
     * Will detach all TagSets provided.
     *
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTagSet(String... fileNames) {
        return registerTagSet(false, fileNames);
    }

    /**
     * Will detach all TranslatablePositionables provided.
     *
     * @param debug     Whether to print debug messages
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTranslatablePositionable(boolean debug, String... fileNames) {
        String[] yaml = addYml(fileNames);
        File[] freshFiles = freshFiles(debug, getRealFileManager().getDirectory(DataAssetType.TRANSLATABLE_POSITIONABLE), yaml);
        BlobLib.getInstance().getTranslatablePositionableManager().continueLoadingAssets(plugin, true, freshFiles);
        if (debug) {
            getPlugin().getLogger().info(" translatable positionable asset " + Arrays.toString(fileNames) + " successfully registered");
        }
        return this;
    }

    /**
     * Will detach all TranslatablePositionables provided.
     *
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTranslatablePositionable(String... fileNames) {
        return registerTranslatablePositionable(false, fileNames);
    }

    /**
     * Will detach all TranslatableAreas provided.
     *
     * @param debug     Whether to print debug messages
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTranslatableArea(boolean debug, String... fileNames) {
        String[] yaml = addYml(fileNames);
        File[] freshFiles = freshFiles(debug, getRealFileManager().getDirectory(DataAssetType.TRANSLATABLE_AREA), yaml);
        BlobLib.getInstance().getTranslatableAreaManager().continueLoadingAssets(plugin, true, freshFiles);
        if (debug) {
            getPlugin().getLogger().info(" translatable area asset " + Arrays.toString(fileNames) + " successfully registered");
        }
        return this;
    }

    /**
     * Will detach all TranslatableAreas provided.
     *
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerTranslatableArea(String... fileNames) {
        return registerTranslatableArea(false, fileNames);
    }

    /**
     * Will detach all LootTables provided.
     *
     * @param debug     Whether to print debug messages
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerLootTable(boolean debug, String... fileNames) {
        String[] json = addJson(fileNames);
        File[] freshFiles = freshFiles(debug, getRealFileManager().getDirectory(DataAssetType.LOOT_TABLE), json);
        BlobLib.getInstance().getLootTableManager().continueLoadingAssets(plugin, true, freshFiles);
        if (debug) {
            getPlugin().getLogger().info(" loot table asset " + Arrays.toString(fileNames) + " successfully registered");
        }
        return this;
    }

    /**
     * Will detach all LootTables provided.
     *
     * @param fileNames The names of the files to detach. Needs to include the extension.
     * @return The ManagerDirector instance for method chaining
     */
    public ManagerDirector registerLootTable(String... fileNames) {
        return registerLootTable(false, fileNames);
    }

    /**
     * Creates a new NamespacedKey.
     *
     * @param key The key
     * @return The NamespacedKey
     */
    public NamespacedKey createNamespacedKey(String key) {
        if (namespacedKeys.containsKey(key)) {
            throw KeySharingException.DEFAULT(key);
        }
        NamespacedKey namespacedKey = new NamespacedKey(plugin, key);
        namespacedKeys.put(key, namespacedKey);
        return namespacedKey;
    }

    public NamespacedKey getNamespacedKey(String key) {
        NamespacedKey namespacedKey = namespacedKeys.get(key);
        return namespacedKey == null ? createNamespacedKey(key) : namespacedKey;
    }

    /**
     * Reloads all namespaced keys.
     */
    public void reloadNamespacedKeys() {
        namespacedKeys.clear();
        createNamespacedKey("tangibleCurrencyKey");
        createNamespacedKey("tangibleCurrencyDenomination");
    }

    /**
     * Loads a BlobLib expansion.
     * It will unzip it and load all assets.
     * All assets that cannot be loaded (because it's either an Action or not a BlobLib asset),
     * will stay in the output directory.
     *
     * @param expansion The expansion file
     * @return Whether the expansion was successfully loaded
     */
    public boolean loadBlobLibExpansion(@NotNull File expansion) {
        Objects.requireNonNull(expansion);
        File expansionDirectory = new File(plugin.getDataFolder(), "expansion");
        if (!expansion.getPath().startsWith(expansionDirectory.getPath()))
            throw new IllegalArgumentException("Expansion must be in '" + expansionDirectory.getPath() + "' directory," +
                    " but was in '" + expansion.getPath() + "'.");
        File outputFile = new File(expansionDirectory, "output");
        if (!outputFile.exists())
            outputFile.mkdirs();
        try (ZipFile zipFile = new ZipFile(expansion)) {
            zipFile.extractAll(outputFile.getAbsolutePath());
        } catch (Exception exception) {
            exception.printStackTrace();
            return false;
        }
        DirectoryAssistant directoryAssistant = DirectoryAssistant.of(outputFile);
        Map<DataAssetType, List<File>> assets = new HashMap<>();
        Map<DataAssetType, File> assetsDirectory = new HashMap<>();
        for (File directory : directoryAssistant.listDirectories()) {
            DataAssetType match = DataAssetType.byEqualsIgnoreObjectName(directory.getName());
            if (match == null)
                continue;
            DirectoryAssistant subDirectory = DirectoryAssistant.of(directory);
            List<File> list = subDirectory.listRecursively("yml").stream().toList();
            assets.put(match, list);
            assetsDirectory.put(match, directory);
        }
        if (assets.isEmpty())
            return true;
        for (DataAssetType assetType : DataAssetType.values()) {
            List<File> files = assets.get(assetType);
            if (files != null && !files.isEmpty()) {
                assetType.getContinueLoading().accept(plugin, files);
                try {
                    FileUtils.deleteDirectory(assetsDirectory.get(assetType));
                } catch (IOException exception) {
                    exception.printStackTrace();
                }
            }
        }
        return true;
    }

    protected Set<Map.Entry<String, Manager>> getManagerEntry() {
        return managers.entrySet();
    }
}
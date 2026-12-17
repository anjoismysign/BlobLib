package io.github.anjoismysign.bloblib;

import io.github.anjoismysign.bloblib.action.Action;
import io.github.anjoismysign.bloblib.command.BlobLibCommand;
import io.github.anjoismysign.bloblib.content.ContentWarningRegistry;
import io.github.anjoismysign.bloblib.content.LocaleOverlay;
import io.github.anjoismysign.bloblib.disguise.DisguiseManager;
import io.github.anjoismysign.bloblib.domain.DataAssetType;
import io.github.anjoismysign.bloblib.event.BlobLibPreReloadEvent;
import io.github.anjoismysign.bloblib.event.BlobLibReloadEvent;
import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.hologram.HologramManager;
import io.github.anjoismysign.bloblib.manager.BlobLibConfigManager;
import io.github.anjoismysign.bloblib.manager.BlobLibFileManager;
import io.github.anjoismysign.bloblib.manager.BlobLibListenerManager;
import io.github.anjoismysign.bloblib.manager.ChatListenerManager;
import io.github.anjoismysign.bloblib.manager.ColorManager;
import io.github.anjoismysign.bloblib.manager.DataAssetManager;
import io.github.anjoismysign.bloblib.manager.DropListenerManager;
import io.github.anjoismysign.bloblib.manager.InventoryManager;
import io.github.anjoismysign.bloblib.manager.InventoryTrackerManager;
import io.github.anjoismysign.bloblib.manager.LocalizableDataAssetManager;
import io.github.anjoismysign.bloblib.manager.LootTableManager;
import io.github.anjoismysign.bloblib.manager.PluginManager;
import io.github.anjoismysign.bloblib.manager.SelPosListenerManager;
import io.github.anjoismysign.bloblib.manager.SelectorListenerManager;
import io.github.anjoismysign.bloblib.manager.TranslatableAreaManager;
import io.github.anjoismysign.bloblib.manager.VariableSelectorManager;
import io.github.anjoismysign.bloblib.manager.fillermanager.FillerManager;
import io.github.anjoismysign.bloblib.message.BlobMessage;
import io.github.anjoismysign.bloblib.message.BlobMessageIO;
import io.github.anjoismysign.bloblib.message.BlobSound;
import io.github.anjoismysign.bloblib.message.BlobSoundReader;
import io.github.anjoismysign.bloblib.message.MessageOverlay;
import io.github.anjoismysign.bloblib.middleman.enginehub.EngineHubManager;
import io.github.anjoismysign.bloblib.middleman.skript.BlobLibSkriptAddon;
import io.github.anjoismysign.bloblib.placeholderapi.TranslatablePH;
import io.github.anjoismysign.bloblib.placeholderapi.WorldGuardPH;
import io.github.anjoismysign.bloblib.positionable.Positionable;
import io.github.anjoismysign.bloblib.positionable.PositionableIO;
import io.github.anjoismysign.bloblib.psa.BukkitPSA;
import io.github.anjoismysign.bloblib.resourcepack.BetterModelSupport;
import io.github.anjoismysign.bloblib.resourcepack.LibreArmorsSupport;
import io.github.anjoismysign.bloblib.resourcepack.PackIndex;
import io.github.anjoismysign.bloblib.resourcepack.ResourcePackGenerator;
import io.github.anjoismysign.bloblib.resourcepack.ResourcePackServer;
import io.github.anjoismysign.bloblib.storage.cache.AssetCache;
import io.github.anjoismysign.bloblib.storage.centralization.AssetCentralizer;
import io.github.anjoismysign.bloblib.tag.TagSet;
import io.github.anjoismysign.bloblib.tag.TagSetIO;
import io.github.anjoismysign.bloblib.translatable.BlobTranslatablePositionable;
import io.github.anjoismysign.bloblib.translatable.TranslatableBlock;
import io.github.anjoismysign.bloblib.translatable.TranslatableItem;
import io.github.anjoismysign.bloblib.translatable.TranslatablePositionable;
import io.github.anjoismysign.bloblib.translatable.TranslatableReader;
import io.github.anjoismysign.bloblib.translatable.TranslatableSnippet;
import io.github.anjoismysign.bloblib.utility.MinecraftVersion;
import io.github.anjoismysign.bloblib.utility.SerializationLib;
import io.github.anjoismysign.bloblib.vault.VaultManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * The main class of the plugin
 */
public class BlobLib extends JavaPlugin {
    private static BlobLib instance;
    private SerializationLib serializationLib;
    private BlobLibUpdater bloblibupdater;
    private BlobLibAPI api;
    @Nullable
    private VaultManager vaultManager;
    private EngineHubManager engineHubManager;
    private DisguiseManager disguiseManager;
    private HologramManager hologramManager;
    private BlobLibFileManager fileManager;
    private InventoryManager inventoryManager;
    private LocalizableDataAssetManager<BlobMessage> messageManager;
    private DataAssetManager<BlobSound> soundManager;
    private FillerManager fillerManager;
    private ChatListenerManager chatManager;
    private SelPosListenerManager positionManager;
    private SelectorListenerManager selectorManager;
    private VariableSelectorManager variableSelectorManager;
    private DropListenerManager dropListenerManager;
    private ColorManager colorManager;
    private PluginManager pluginManager;
    private DataAssetManager<Action<Entity>> actionManager;
    private BlobLibConfigManager configManager;
    private BlobLibListenerManager listenerManager;
    private InventoryTrackerManager inventoryTrackerManager;
    private LocalizableDataAssetManager<TranslatableSnippet> translatableSnippetManager;
    private LocalizableDataAssetManager<TranslatableBlock> translatableBlockManager;
    private LocalizableDataAssetManager<TranslatableItem> translatableItemManager;
    private LocalizableDataAssetManager<TranslatablePositionable> translatablePositionableManager;
    private TranslatableAreaManager translatableAreaManager;
    private DataAssetManager<TagSet> tagSetManager;
    private LootTableManager lootTableManager;
    private MinecraftVersion running;
    private SoulAPI soulAPI;
    private UniqueAPI uniqueAPI;
    private FluidPressureAPI fluidPressureAPI;
    private ProjectileDamageAPI projectileDamageAPI;
    private volatile boolean loaded;

    /**
     * Will retrieve the instance of the plugin
     *
     * @return The instance of the plugin
     */
    public static BlobLib getInstance() {
        return instance;
    }

    /**
     * Will retrieve the VaultManager
     *
     * @return The VaultManager, or null if Vault is not installed
     */
    @Nullable
    public static VaultManager vaultManager() {
        return getInstance().getVaultManager();
    }

    /**
     * Called when the plugin is enabled
     */
    @Override
    public void onEnable() {
        instance = this;
        serializationLib = SerializationLib.getInstance();
        BukkitPSA.INSTANCE.load(this);
        running = MinecraftVersion.getRunning();
        soulAPI = SoulAPI.getInstance(this);
        uniqueAPI = UniqueAPI.getInstance(this);
        fluidPressureAPI = FluidPressureAPI.getInstance(this);
        projectileDamageAPI = ProjectileDamageAPI.getInstance(this);
        api = BlobLibAPI.getInstance(this);
        bloblibupdater = new BlobLibUpdater(this);
        pluginManager = PluginManager.getInstance();
        colorManager = new ColorManager();
        fileManager = new BlobLibFileManager();
        fileManager.unpackYamlFile("/BlobInventory", "CurrencyBuilder", false);
        engineHubManager = EngineHubManager.getInstance();
        configManager = BlobLibConfigManager.getInstance(this);

        soundManager = DataAssetManager.of(fileManager.getDirectory(DataAssetType.BLOB_SOUND),
                BlobSoundReader::read,
                DataAssetType.BLOB_SOUND,
                section -> section.isString("Sound"));
        inventoryManager = new InventoryManager();
        inventoryTrackerManager = new InventoryTrackerManager();
        translatableSnippetManager = LocalizableDataAssetManager
                .of(fileManager.getDirectory(DataAssetType.TRANSLATABLE_SNIPPET),
                        TranslatableReader::SNIPPET,
                        DataAssetType.TRANSLATABLE_SNIPPET,
                        section -> section.isString("Snippet"));
        translatableBlockManager = LocalizableDataAssetManager
                .of(fileManager.getDirectory(DataAssetType.TRANSLATABLE_BLOCK),
                        TranslatableReader::BLOCK,
                        DataAssetType.TRANSLATABLE_BLOCK,
                        section -> !section.getStringList("Block").isEmpty());
        tagSetManager = DataAssetManager.of(fileManager.getDirectory(DataAssetType.TAG_SET),
                TagSetIO::READ,
                DataAssetType.TAG_SET,
                section -> section.isList("Inclusions") ||
                        !section.getStringList("Include-Set").isEmpty());
        lootTableManager = new LootTableManager(this);
        translatableItemManager = LocalizableDataAssetManager
                .of(fileManager.getDirectory(DataAssetType.TRANSLATABLE_ITEM),
                        (LocalizableDataAssetManager.AssetReader<TranslatableItem>) TranslatableReader::ITEM,
                        DataAssetType.TRANSLATABLE_ITEM,
                        section -> section.isConfigurationSection("ItemStack"));
        translatablePositionableManager = LocalizableDataAssetManager
                .of(fileManager.getDirectory(DataAssetType.TRANSLATABLE_POSITIONABLE),
                        (section, locale, key, filePath) -> {
                            @Nullable String display = section.getString("Display");
                            if (display == null) {
                                throw new ConfigurationFieldException("'Display' is missing or not set");
                            }
                            if (!LocaleOverlay.isDefault(locale)) {
                                LocaleOverlay.warnStrayFields(DataAssetType.TRANSLATABLE_POSITIONABLE,
                                        key, locale, filePath, section, Set.of("Display"));
                                return TranslatablePositionable.forLocale(key, locale, display);
                            }
                            Positionable positionable = PositionableIO.INSTANCE.read(section);
                            return BlobTranslatablePositionable.of(key, locale, display, positionable);
                        },
                        DataAssetType.TRANSLATABLE_POSITIONABLE,
                        (section, locale) -> section.isString("Display") && (!LocaleOverlay.isDefault(locale) || (section.isDouble("X") && section.isDouble("Y") && section.isDouble("Z"))));
        translatableAreaManager = TranslatableAreaManager.of();
        messageManager = LocalizableDataAssetManager.of(fileManager.getDirectory(DataAssetType.BLOB_MESSAGE),
                        BlobMessageIO.INSTANCE::read,
                        DataAssetType.BLOB_MESSAGE,
                        (section, locale) -> LocaleOverlay.isDefault(locale)
                                ? section.isString("Chat") || section.isString("Actionbar")
                                || (section.isString("Title") && section.isString("Subtitle"))
                                : MessageOverlay.declaresText(section))
                .overlaying(MessageOverlay.INSTANCE);
        actionManager = DataAssetManager.of(fileManager.getDirectory(DataAssetType.ACTION),
                (section, key) -> Action.fromConfigurationSection(section),
                DataAssetType.ACTION,
                section -> section.isString("Type"));
        fillerManager = new FillerManager();
        // VaultManager reaches Vault's classes, so it only exists when Vault is installed
        if (isVaultInstalled())
            vaultManager = new VaultManager();
        disguiseManager = new DisguiseManager();
        hologramManager = new HologramManager();
        chatManager = new ChatListenerManager();
        positionManager = new SelPosListenerManager();
        selectorManager = new SelectorListenerManager();
        variableSelectorManager = new VariableSelectorManager();
        dropListenerManager = new DropListenerManager();
        listenerManager = BlobLibListenerManager.getInstance(configManager);

        //Load reloadable managers
        reload();
        BlobLibCommand.INSTANCE.initialize();
        BetterModelSupport.INSTANCE.load(this);
        LibreArmorsSupport.INSTANCE.load(this);

        Bukkit.getScheduler().runTask(this, () -> {
            TranslatablePH.getInstance(this);
            if (engineHubManager.isWorldGuardInstalled())
                WorldGuardPH.getInstance(this);
            disguiseManager.load();
            if (Bukkit.getPluginManager().isPluginEnabled("Skript")){
                new BlobLibSkriptAddon();
            }
            // every plugin has loaded its assets by the first tick
            Bukkit.getScheduler().runTaskAsynchronously(this, AssetCache.INSTANCE::flush);
            loaded = true;
            buildResourcePack();
        });
        // catches assets loaded later, such as by '/bloblib reload' or late plugins
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, AssetCache.INSTANCE::flush, 20L * 60, 20L * 60);
    }

    /**
     * Called when the plugin is disabled
     */
    @Override
    public void onDisable() {
        ResourcePackServer.INSTANCE.stop();
        AssetCache.INSTANCE.flush();
    }

    /**
     * Will reload all the managers
     */
    /**
     * Builds every locale overlay that has been read but not merged yet, across every
     * manager that supports them.
     * <p>
     * Overlays cannot be built while their file is read, since the en_us file they
     * inherit from is not guaranteed to have loaded yet, and third party plugins load
     * their own content during their onEnable.
     */
    public void materializeOverlays() {
        inventoryManager.materializeOverlays();
        messageManager.materializeOverlays();
    }

    public void reload() {
        org.bukkit.plugin.PluginManager pluginManager = Bukkit.getPluginManager();
        BlobLibPreReloadEvent preReloadEvent = new BlobLibPreReloadEvent();
        pluginManager.callEvent(preReloadEvent);
        ContentWarningRegistry.INSTANCE.clear();

        configManager.reload();
        PackIndex.INSTANCE.scan();
        ResourcePackServer.INSTANCE.reload();
        AssetCentralizer.INSTANCE.reload(configManager.isCentralizeAssets());
        AssetCache.INSTANCE.reload(configManager.isCacheAssets());
        listenerManager.reload();
        soundManager.reload();
        tagSetManager.reload();
        translatableSnippetManager.reload();
        translatableBlockManager.reload();
        translatableItemManager.reload();
        translatablePositionableManager.reload();
        translatableAreaManager.reload();
        messageManager.reload();
        actionManager.reload();
        lootTableManager.reload();
        inventoryManager.reload();
        getPluginManager().reload();
        materializeOverlays();

        BlobLibReloadEvent reloadEvent = new BlobLibReloadEvent();
        pluginManager.callEvent(reloadEvent);
        // on enable, other plugins load their TranslatableItems after this, so it waits for the first tick
        if (loaded) {
            buildResourcePack();
            // LibreArmors builds plugins/BlobLib/pack/armors, and BlobLib merges its pack once it does
            LibreArmorsSupport.INSTANCE.reload();
        }
    }

    /**
     * Generates plugins/BlobLib/generated/resourcepack.zip out of plugins/BlobLib/pack,
     * logging the outcome.
     */
    public void buildResourcePack() {
        ResourcePackGenerator.INSTANCE.build(result -> {
            if (result.failed() || result.isEmpty())
                return;
            getLogger().info("Generated the resource pack with " + result.models() + " item model(s) and " +
                    result.equipment() + " equipment asset(s) at " + result.zip() + " (SHA-1 " + result.sha1() + ")");
        });
    }

    /**
     * @return Whether the first tick after enabling, where every plugin has loaded its assets, has run.
     */
    public boolean isLoaded() {
        return loaded;
    }

    public BlobLibAPI getAPI() {
        return api;
    }

    public BlobLibUpdater getBloblibupdater() {
        return bloblibupdater;
    }

    /**
     * Will retrieve the plugin manager.
     * This manager will handle all the plugins that are using BlobLib.
     */
    public PluginManager getPluginManager() {
        return pluginManager;
    }

    /**
     * Will retrieve the color manager.
     *
     * @return The color manager
     */
    public ColorManager getColorManager() {
        return colorManager;
    }

    /**
     * Will retrieve the FileManager
     *
     * @return The FileManager
     */
    public BlobLibFileManager getFileManager() {
        return fileManager;
    }

    /**
     * Will retrieve the InventoryManager
     *
     * @return The InventoryManager
     */
    public InventoryManager getInventoryManager() {
        return inventoryManager;
    }

    public InventoryTrackerManager getInventoryTrackerManager() {
        return inventoryTrackerManager;
    }

    public LocalizableDataAssetManager<TranslatableSnippet> getTranslatableSnippetManager() {
        return translatableSnippetManager;
    }

    public LocalizableDataAssetManager<TranslatableBlock> getTranslatableBlockManager() {
        return translatableBlockManager;
    }

    public LocalizableDataAssetManager<TranslatableItem> getTranslatableItemManager() {
        return translatableItemManager;
    }

    public LocalizableDataAssetManager<TranslatablePositionable> getTranslatablePositionableManager() {
        return translatablePositionableManager;
    }

    public TranslatableAreaManager getTranslatableAreaManager() {
        return translatableAreaManager;
    }

    public DataAssetManager<TagSet> getTagSetManager() {
        return tagSetManager;
    }

    public LootTableManager getLootTableManager() {
        return lootTableManager;
    }

    /**
     * Will retrieve the MessageManager
     *
     * @return The MessageManager
     */
    public LocalizableDataAssetManager<BlobMessage> getMessageManager() {
        return messageManager;
    }

    /**
     * Will retrieve the ActionManager
     *
     * @return The ActionManager
     */
    public DataAssetManager<Action<Entity>> getActionManager() {
        return actionManager;
    }

    /**
     * Will retrieve the SoundManager
     *
     * @return The SoundManager
     */
    public DataAssetManager<BlobSound> getSoundManager() {
        return soundManager;
    }

    /**
     * Will retrieve the VaultManager
     *
     * @return The VaultManager, or null if Vault is not installed
     */
    @Nullable
    public VaultManager getVaultManager() {
        return vaultManager;
    }

    /**
     * Whether Vault is installed with the VaultAPI2 classes BlobLib uses
     * (MultiEconomy, IdentityEconomy and Profile).
     * BlobLib doesn't ship Vault's classes, so none of them can be touched otherwise.
     *
     * @return true if Vault is installed and provides VaultAPI2
     */
    private boolean isVaultInstalled() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null)
            return false;
        try {
            Class.forName("net.milkbowl.vault.economy.MultiEconomy");
            Class.forName("net.milkbowl.vault.economy.IdentityEconomy");
            Class.forName("net.milkbowl.vault.profile.Profile");
            return true;
        } catch (ClassNotFoundException exception) {
            getLogger().warning("Vault is installed but doesn't provide VaultAPI2, disabling economy, permissions and profile features");
            return false;
        }
    }

    /**
     * Will retrieve the HologramManager
     *
     * @return The HologramManager
     */
    public HologramManager getHologramManager() {
        return hologramManager;
    }

    /**
     * Will retrieve the ChatListenerManager
     *
     * @return The ChatListenerManager
     */
    public ChatListenerManager getChatManager() {
        return chatManager;
    }

    /**
     * Will retrieve the SelectPositionListenerManager(SelPosListenerManager)
     *
     * @return The SelPosListenerManager
     */
    public SelPosListenerManager getPositionManager() {
        return positionManager;
    }

    /**
     * Will retrieve the SelectorListenerManager
     *
     * @return The SelectorListenerManager
     */
    public SelectorListenerManager getSelectorManager() {
        return selectorManager;
    }

    /**
     * Will retrieve the VariableSelectorManager
     *
     * @return The VariableSelectorManager
     */
    public VariableSelectorManager getVariableSelectorManager() {
        return variableSelectorManager;
    }

    /**
     * Will retrieve the FillerManager
     *
     * @return The FillerManager
     */
    public FillerManager getFillerManager() {
        return fillerManager;
    }

    /**
     * Will retrieve the DropListenerManager
     *
     * @return The DropListenerManager
     */
    public DropListenerManager getDropListenerManager() {
        return dropListenerManager;
    }

    /**
     * Will retrieve the EngineHubManager
     *
     * @return The EngineHubManager
     */
    public EngineHubManager getEngineHubManager() {
        return engineHubManager;
    }

    /**
     * Will retrieve the DisguiseManager
     *
     * @return The DisguiseManager
     */
    public DisguiseManager getDisguiseManager() {
        return disguiseManager;
    }
}

package io.github.anjoismysign.bloblib.manager;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.domain.ConfigDecorator;
import io.github.anjoismysign.bloblib.domain.LocaleDefault;
import io.github.anjoismysign.bloblib.listener.ListenersSection;
import io.github.anjoismysign.bloblib.listener.TinyEventListener;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

public class BlobLibConfigManager {
    private static BlobLibConfigManager instance;

    public static BlobLibConfigManager getInstance(BlobLib director) {
        if (instance == null) {
            if (director == null)
                throw new NullPointerException("injected dependency is null");
            BlobLibConfigManager.instance = new BlobLibConfigManager(director);
        }
        return instance;
    }

    public static BlobLibConfigManager getInstance() {
        return getInstance(null);
    }

    private final BlobLib plugin;
    private final Logger logger;
    private TinyEventListener displayRiding;
    private TinyEventListener itemConsumeUpdateInventory;
    private TinyEventListener contentWarning;
    private String consoleLocale;
    private Map<String, String> defaultLocale;
    private boolean verbose;
    private boolean centralizeAssets;
    private boolean cacheAssets;
    private String resourcePackNamespace;
    private boolean mergeBetterModelPack;
    private boolean mergeLibreArmorsPack;
    private boolean serveResourcePack;
    private int resourcePackServerPort;
    private String resourcePackServerBind;
    private String resourcePackServerHost;
    private boolean resourcePackRequired;
    private String resourcePackPrompt;
    private TranslatableRarities rarities;

    private static final Path CONFIG_PATH = BlobLib.getInstance().getDataFolder().toPath().resolve("config.yml");

    private BlobLibConfigManager(BlobLib plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        reload();
    }

    public void reload() {
        defaultLocale = new HashMap<>();
        plugin.reloadConfig();
        plugin.saveDefaultConfig();
        ConfigDecorator configDecorator = new ConfigDecorator(plugin);
        ConfigurationSection settingsSection = configDecorator.reloadAndGetSection("Settings");
        verbose = settingsSection.getBoolean("Verbose", false);
        centralizeAssets = settingsSection.getBoolean("Centralize-Assets", false);
        cacheAssets = settingsSection.getBoolean("Cache-Assets", true);
        resourcePackNamespace = settingsSection.getString("Resource-Pack-Namespace", "bloblib");
        mergeBetterModelPack = settingsSection.getBoolean("Merge-BetterModel-Pack", true);
        mergeLibreArmorsPack = settingsSection.getBoolean("Merge-LibreArmors-Pack", true);
        if (!resourcePackNamespace.matches("[a-z0-9_.\\-]+") || resourcePackNamespace.equals("minecraft")) {
            logger.severe("'Settings.Resource-Pack-Namespace' must be lowercase letters, digits, '_', '-' or '.', " +
                    "and cannot be 'minecraft'. Using 'bloblib' instead \nAt: " + CONFIG_PATH);
            resourcePackNamespace = "bloblib";
        }
        ConfigurationSection packServerSection = configDecorator.reloadAndGetSection("Resource-Pack-Server");
        serveResourcePack = packServerSection.getBoolean("Enabled", false);
        resourcePackServerPort = packServerSection.getInt("Port", 8164);
        if (resourcePackServerPort < 1 || resourcePackServerPort > 65535) {
            logger.severe("'Resource-Pack-Server.Port' must be between 1 and 65535. Using 8164 instead \nAt: " + CONFIG_PATH);
            resourcePackServerPort = 8164;
        }
        resourcePackServerBind = packServerSection.getString("Bind", "").trim();
        resourcePackServerHost = packServerSection.getString("Host", "").trim();
        resourcePackRequired = packServerSection.getBoolean("Required", false);
        resourcePackPrompt = packServerSection.getString("Prompt", "");
        ConfigurationSection localeSection = configDecorator.reloadAndGetSection("Locale");
        if (!localeSection.isString("Console")){
            plugin.getLogger().severe("'Locale.Console' must be a String! \nAt: "+CONFIG_PATH);
            consoleLocale = "en_us";
        } else {
            consoleLocale = localeSection.getString("Console", "en_us");
        }
        Set<LocaleDefault> set;
        if (localeSection.isConfigurationSection("Default-To")) {
            set = LocaleDefault.READ(localeSection.getConfigurationSection("Default-To"));
        } else {
            plugin.getLogger().severe("'Locale.Default-To' must be a mapping/object! \nAt: "+CONFIG_PATH);
            set = Set.of();
        }
        set.forEach(localeDefault -> {
            String to = localeDefault.to();
            List<String> from = localeDefault.from();
            from.forEach(fromLocale -> {
                if (defaultLocale.containsKey(fromLocale)) {
                    logger.severe("Duplicate default description for " + fromLocale);
                    return;
                }
                defaultLocale.put(fromLocale, to);
            });
        });
        ListenersSection listenersSection = configDecorator.reloadAndGetListeners();
        displayRiding = listenersSection.tinyEventListener("Display-Unriding", false);
        itemConsumeUpdateInventory = listenersSection.tinyEventListener("Item-Consume-Update-Inventory", false);
        contentWarning = listenersSection.tinyEventListener("Content-Warning", true);

        plugin.saveResource("rarity.yml", false);
        File rarity = new File(plugin.getDataFolder(), "rarity.yml");
        rarities = TranslatableRarities.of(YamlConfiguration.loadConfiguration(rarity));
    }

    public TinyEventListener getDisplayRiding() {
        return displayRiding;
    }

    public TinyEventListener getItemConsumeUpdateInventory() {
        return itemConsumeUpdateInventory;
    }

    public TinyEventListener getContentWarning() {
        return contentWarning;
    }

    /**
     * Will return the locale to use for console messages.
     *
     * @return the locale to use for console messages
     */
    public String getConsoleLocale() {
        return consoleLocale;
    }

    /**
     * Returns the locale to use for console messages.
     *
     * @param locale the locale to use
     * @return the locale to use for console messages
     */
    public String getRealLocale(String locale) {
        return defaultLocale.getOrDefault(locale, locale);
    }

    public boolean isVerbose() {
        return verbose;
    }

    /**
     * Whether BlobPlugins' assets should be centralized inside BlobLib's directory.
     *
     * @return true if 'Settings.Centralize-Assets' is enabled
     */
    public boolean isCentralizeAssets() {
        return centralizeAssets;
    }

    /**
     * Whether parsed data asset files are cached in plugins/BlobLib/cache.
     *
     * @return true if 'Settings.Cache-Assets' is enabled
     */
    public boolean isCacheAssets() {
        return cacheAssets;
    }

    /**
     * The namespace the generated resource pack places its assets in.
     *
     * @return 'Settings.Resource-Pack-Namespace', 'bloblib' by default
     */
    public String getResourcePackNamespace() {
        return resourcePackNamespace;
    }

    /**
     * Whether the resource pack BetterModel generates, if it is enabled, is merged
     * into the one BlobLib generates.
     *
     * @return 'Settings.Merge-BetterModel-Pack', true by default
     */
    public boolean isMergeBetterModelPack() {
        return mergeBetterModelPack;
    }

    /**
     * Whether the resource pack LibreArmors generates, if it is enabled, is merged
     * into the one BlobLib generates.
     *
     * @return 'Settings.Merge-LibreArmors-Pack', true by default
     */
    public boolean isMergeLibreArmorsPack() {
        return mergeLibreArmorsPack;
    }

    /**
     * Whether BlobLib serves its generated resource pack itself and sends it to
     * every player that joins.
     *
     * @return 'Resource-Pack-Server.Enabled', false by default
     */
    public boolean isServeResourcePack() {
        return serveResourcePack;
    }

    /**
     * @return 'Resource-Pack-Server.Port', the port the resource pack is served on, 8164 by default
     */
    public int getResourcePackServerPort() {
        return resourcePackServerPort;
    }

    /**
     * @return 'Resource-Pack-Server.Bind', the local address the resource pack server
     * listens on, or empty to listen on every address
     */
    public String getResourcePackServerBind() {
        return resourcePackServerBind;
    }

    /**
     * @return 'Resource-Pack-Server.Host', the address players download the resource
     * pack from, or empty to use the one each player connected with
     */
    public String getResourcePackServerHost() {
        return resourcePackServerHost;
    }

    /**
     * @return 'Resource-Pack-Server.Required', whether players that decline the resource pack are kicked
     */
    public boolean isResourcePackRequired() {
        return resourcePackRequired;
    }

    /**
     * @return 'Resource-Pack-Server.Prompt', the message shown when asking for the resource pack, or empty
     */
    public String getResourcePackPrompt() {
        return resourcePackPrompt;
    }

    public TranslatableRarities getRarities() {
        return rarities;
    }
}
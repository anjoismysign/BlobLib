package io.github.anjoismysign.bloblib.vault;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.vault.economy.Absent;
import io.github.anjoismysign.bloblib.vault.economy.Found;
import io.github.anjoismysign.bloblib.vault.economy.VaultEconomyWorker;
import io.github.anjoismysign.bloblib.vault.multieconomy.ElasticEconomy;
import io.github.anjoismysign.bloblib.vault.permissions.AbsentPerms;
import io.github.anjoismysign.bloblib.vault.permissions.FoundPerms;
import io.github.anjoismysign.bloblib.vault.permissions.VaultPermissionsWorker;
import io.github.anjoismysign.bloblib.vault.profile.ElasticProfile;
import net.milkbowl.vault.economy.AbstractEconomy;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.MultiEconomy;
import net.milkbowl.vault.permission.Permission;
import net.milkbowl.vault.profile.Profile;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServiceRegisterEvent;
import org.bukkit.event.server.ServiceUnregisterEvent;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicesManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

public class VaultManager implements Listener {
    private static final Logger LOGGER = BlobLib.getInstance().getLogger();
    private VaultEconomyWorker vaultEconomyWorker = new Absent();
    private VaultPermissionsWorker vaultPermissionsWorker;
    private Economy economy = null;
    private ElasticEconomy elasticEconomy = new io.github.anjoismysign.bloblib.vault.multieconomy.Absent();
    private Permission permission = null;
    private boolean vaultEcoInstalled = false;
    private boolean vaultMultiEcoInstalled = false;
    private boolean vaultPermsInstalled = false;
    private boolean singleEconomy = false;
    private ElasticProfile elasticProfile = ElasticProfile.absent();
    private boolean vaultProfileInstalled = false;
    private final ServicesManager servicesManager = Bukkit.getServicesManager();

    public VaultManager() {
        setupEconomy();
        setupPermissions();
        setupProfile();
        Bukkit.getPluginManager().registerEvents(this, BlobLib.getInstance());
    }

    @EventHandler
    public void onUnregister(ServiceUnregisterEvent event) {
        RegisteredServiceProvider<?> eventProvider = event.getProvider();
        switch (eventProvider.getService().getName()) {
            case "net.milkbowl.vault.economy.Economy" -> {
                vaultEconomyWorker = new Absent();
                RegisteredServiceProvider<Economy> provider = servicesManager.getRegistration(Economy.class);
                if (provider == null)
                    vaultEcoInstalled = false;
                else
                    setupEconomy();
            }
            case "net.milkbowl.vault.permission.Permission" -> {
                vaultPermissionsWorker = new AbsentPerms();
                RegisteredServiceProvider<Permission> provider = servicesManager.getRegistration(Permission.class);
                if (provider == null)
                    vaultPermsInstalled = false;
                else
                    setupPermissions();
            }
            case "net.milkbowl.vault.economy.MultiEconomy" -> {
                elasticEconomy = new io.github.anjoismysign.bloblib.vault.multieconomy.Absent();
                Class<?> clazz = eventProvider.getProvider().getClass();
                RegisteredServiceProvider<?> provider = servicesManager.getRegistration(clazz);
                if (provider == null) {
                    vaultMultiEcoInstalled = false;
                    singleEconomy = false;
                } else
                    setupEconomy();
            }
            case "net.milkbowl.vault.profile.Profile" -> {
                elasticProfile = ElasticProfile.absent();
                RegisteredServiceProvider<Profile> provider = servicesManager.getRegistration(Profile.class);
                if (provider == null)
                    vaultProfileInstalled = false;
                else
                    setupProfile();
            }
            default -> {
            }
        }
    }

    @SuppressWarnings("unchecked")
    @EventHandler
    public void onRegister(ServiceRegisterEvent event) {
        RegisteredServiceProvider<?> eventProvider = event.getProvider();
        switch (eventProvider.getService().getName()) {
            case "net.milkbowl.vault.economy.AbstractEconomy" -> {
                RegisteredServiceProvider<AbstractEconomy> provider = (RegisteredServiceProvider<AbstractEconomy>) eventProvider;
                vaultEconomyWorker = new Found(provider.getProvider());
                vaultEcoInstalled = true;
                BlobLib.getInstance().getLogger().fine("Vault AbstractEconomy override");
            }
            case "net.milkbowl.vault.economy.Economy" -> {
                RegisteredServiceProvider<Economy> provider = (RegisteredServiceProvider<Economy>) eventProvider;
                vaultEconomyWorker = new Found(provider.getProvider());
                vaultEcoInstalled = true;
                BlobLib.getInstance().getLogger().fine("Vault Economy override");
            }
            case "net.milkbowl.vault.permission.Permission" -> {
                RegisteredServiceProvider<Permission> provider = (RegisteredServiceProvider<Permission>) eventProvider;
                try {
                    vaultPermissionsWorker = new FoundPerms(provider.getProvider());
                    vaultPermsInstalled = true;
                    BlobLib.getInstance().getLogger().fine("Vault Permissions override");
                } catch (ClassCastException ignored) {
                }
            }
            case "net.milkbowl.vault.economy.MultiEconomy" -> {
                elasticEconomy = ElasticEconomy.of(eventProvider.getProvider());
                vaultMultiEcoInstalled = true;
                BlobLib.getInstance().getLogger().fine("Vault MultiEconomy override");
            }
            case "net.milkbowl.vault.profile.Profile" -> {
                elasticProfile = ElasticProfile.of(eventProvider.getProvider());
                vaultProfileInstalled = true;
                BlobLib.getInstance().getLogger().fine("Vault Profile override");
            }
        }

        if (eventProvider.getService() == Economy.class ||
                eventProvider.getService().getName()
                        .equals("net.milkbowl.vault.economy.MultiEconomy")) {
            setupEconomy();
        } else if (eventProvider.getService() == Permission.class) {
            setupPermissions();
        } else if (eventProvider.getService() == Profile.class) {
            setupProfile();
        }
    }

    /**
     * @return Vault Economy Worker
     * @Deprecated Use {@link #getElasticEconomy()} instead
     * If no MultiEconomy is provided by the Economy Plugin,
     * all implementations will return the same Economy,
     * which is also the default economy.
     */
    @Deprecated
    public VaultEconomyWorker getVaultEconomyWorker() {
        return vaultEconomyWorker;
    }

    public VaultPermissionsWorker getVaultPermissionsWorker() {
        return vaultPermissionsWorker;
    }

    public ElasticEconomy getElasticEconomy() {
        return elasticEconomy;
    }

    public ElasticProfile getElasticProfile() {
        return elasticProfile;
    }

    public boolean isVaultProfileInstalled() {
        return vaultProfileInstalled;
    }

    public boolean isVaultEcoInstalled() {
        return vaultEcoInstalled;
    }

    public boolean isVaultPermsInstalled() {
        return vaultPermsInstalled;
    }

    public boolean isVaultMultiEcoInstalled() {
        return vaultMultiEcoInstalled;
    }

    public boolean isSingleEconomy() {
        return singleEconomy;
    }

    /**
     * Whether a player has an amount of money.
     *
     * @param uniqueId       the player
     * @param amount         the amount
     * @param implementation the economy implementation (currency), or null for the default one
     * @return true if the player has it, false if not or if there is no economy
     */
    public boolean has(@NotNull UUID uniqueId, double amount, @Nullable String implementation) {
        if (elasticEconomy.isAbsent())
            return false;
        return elasticEconomy.map(Optional.ofNullable(implementation)).has(uniqueId, amount);
    }

    /**
     * Withdraws an amount of money from a player. Does nothing if there is no economy.
     *
     * @param uniqueId       the player
     * @param amount         the amount
     * @param implementation the economy implementation (currency), or null for the default one
     */
    public void withdraw(@NotNull UUID uniqueId, double amount, @Nullable String implementation) {
        if (elasticEconomy.isAbsent())
            return;
        elasticEconomy.map(Optional.ofNullable(implementation)).withdraw(uniqueId, amount);
    }

    /**
     * Determines if all packages in a String array are within the Classpath
     * This is the best way to determine if a specific plugin exists and will be
     * loaded. If the plugin package isn't loaded, we shouldn't bother waiting
     * for it!
     *
     * @param packages String Array of package names to check
     * @return Success or Failure
     */
    private static boolean packagesExists(String... packages) {
        try {
            for (String pkg : packages) {
                Class.forName(pkg);
            }
            return true;
        } catch (Exception exception) {
            return false;
        }
    }

    private boolean hasEconomyProvider() {
        RegisteredServiceProvider<Economy> economyServiceProvider = servicesManager.getRegistration(Economy.class);
        if (economyServiceProvider == null)
            return false;
        vaultEcoInstalled = true;
        economy = economyServiceProvider.getProvider();
        vaultEconomyWorker = new Found(economy);
        return true;
    }

    private boolean hasMultiEconomyProvider() {
        if (!packagesExists("net.milkbowl.vault.economy.MultiEconomy")) {
            BlobLib.getInstance().getLogger().info("Not using Vault2, disabling MultiEconomy features");
            return false;
        }
        BlobLib.getInstance().getLogger().info("Detected Vault2, enabling MultiEconomy features");
        RegisteredServiceProvider<?> multieconomyServiceProvider = servicesManager.getRegistration(MultiEconomy.class);
        if (multieconomyServiceProvider == null) {
            if (!vaultEcoInstalled)
                return false;
            RegisteredServiceProvider<Economy> economyServiceProvider = servicesManager.getRegistration(Economy.class);
            ElasticEconomy legacy = ElasticEconomy.of(economyServiceProvider.getProvider());
            if (legacy == null)
                return false;
            elasticEconomy = legacy;
            vaultMultiEcoInstalled = true;
            singleEconomy = true;
            return true;
        }
        ElasticEconomy multi = ElasticEconomy.of(multieconomyServiceProvider.getProvider());
        if (multi == null)
            return false;
        vaultMultiEcoInstalled = true;
        elasticEconomy = multi;
        return true;
    }

    private boolean hasProfileProvider() {
        if (!packagesExists("net.milkbowl.vault.profile.Profile")) {
            BlobLib.getInstance().getLogger().info("Not using Vault2, disabling Profile features");
            return false;
        }
        RegisteredServiceProvider<?> profileProvider = servicesManager.getRegistration(Profile.class);
        if (profileProvider == null)
            return false;
        elasticProfile = ElasticProfile.of(profileProvider.getProvider());
        vaultProfileInstalled = true;
        return true;
    }

    private boolean hasPermissionsProvider() {
        RegisteredServiceProvider<Permission> rsp = Bukkit.getServer().getServicesManager().getRegistration(Permission.class);
        if (rsp == null)
            return false;
        permission = rsp.getProvider();
        return permission != null;
    }

    public void setupEconomy() {
        if (Bukkit.getServer().getPluginManager().getPlugin("Vault") == null)
            return;
        hasEconomyProvider();
        hasMultiEconomyProvider();
    }

    public void setupPermissions() {
        if (!hasPermissionsProvider()) {
            LOGGER.warning("Vault dependency / permissions plugin not found, disabling permissions features.");
            vaultPermissionsWorker = new AbsentPerms();
        } else {
            vaultPermissionsWorker = new FoundPerms(permission);
            vaultPermsInstalled = true;
        }
    }

    public void setupProfile() {
        if (Bukkit.getServer().getPluginManager().getPlugin("Vault") == null)
            return;
        hasProfileProvider();
    }
}

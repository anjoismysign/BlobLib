package io.github.anjoismysign.bloblib.api;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.vault.VaultManager;
import io.github.anjoismysign.bloblib.vault.multieconomy.ElasticEconomy;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.Nullable;

public class BlobLibEconomyAPI {
    private static BlobLibEconomyAPI instance;
    private final BlobLib plugin;

    private BlobLibEconomyAPI(BlobLib plugin) {
        this.plugin = plugin;
    }

    public static BlobLibEconomyAPI getInstance(BlobLib plugin) {
        if (instance == null) {
            if (plugin == null)
                throw new NullPointerException("injected dependency is null");
            BlobLibEconomyAPI.instance = new BlobLibEconomyAPI(plugin);
        }
        return instance;
    }

    public static BlobLibEconomyAPI getInstance() {
        return getInstance(null);
    }

    /**
     * @return The ElasticEconomy, or null if Vault is not installed
     */
    @Nullable
    public ElasticEconomy getElasticEconomy() {
        @Nullable VaultManager vaultManager = plugin.getVaultManager();
        if (vaultManager == null) {
            Bukkit.getLogger().severe("ElasticEconomy is not present because Vault is not installed");
            return null;
        }
        ElasticEconomy economy = vaultManager.getElasticEconomy();
        if (economy.isAbsent())
            Bukkit.getLogger().severe("ElasticEconomy is not present. This is " +
                    "because there is no legacy Economy provider nor a MultiEconomy provider...");
        return economy;
    }

    /**
     * @return true if a vault permission provider plugin is being used
     */
    public boolean hasVaultPermissionsProvider() {
        @Nullable VaultManager vaultManager = plugin.getVaultManager();
        return vaultManager != null && vaultManager.isVaultPermsInstalled();
    }
}

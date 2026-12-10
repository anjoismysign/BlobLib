package io.github.anjoismysign.bloblib.resourcepack;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.manager.BlobLibConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginEnableEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Soft dependency on BetterModel: once BetterModel is enabled, the resource pack it
 * generates on every reload is merged into plugins/BlobLib/generated/resourcepack.zip,
 * so server admins only need to send BlobLib's resource pack.
 * <p>
 * This class does not touch BetterModel's classes, so it is safe to load without it:
 * only {@link BetterModelHook} does.
 */
public enum BetterModelSupport implements Listener {
    INSTANCE;

    public static final String PLUGIN_NAME = "BetterModel";

    private volatile boolean hooked;
    @Nullable
    private volatile ExternalPack pack;

    /**
     * Hooks into BetterModel if it is enabled, or once it is.
     */
    public void load(@NotNull BlobLib plugin) {
        if (Bukkit.getPluginManager().isPluginEnabled(PLUGIN_NAME)) {
            hook(plugin);
            return;
        }
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void onEnable(PluginEnableEvent event) {
        if (event.getPlugin().getName().equals(PLUGIN_NAME))
            hook(BlobLib.getInstance());
    }

    private void hook(@NotNull BlobLib plugin) {
        if (hooked)
            return;
        try {
            BetterModelHook.subscribe(plugin, this::accept);
            hooked = true;
            plugin.getLogger().info("Hooked into BetterModel: its resource pack is merged into BlobLib's");
        } catch (LinkageError | RuntimeException exception) {
            plugin.getLogger().warning("Could not hook into BetterModel, its resource pack is not merged into BlobLib's: " + exception);
        }
    }

    /**
     * Called with BetterModel's resource pack each time BetterModel finishes reloading,
     * from whichever thread it reloaded in.
     */
    private void accept(@NotNull ExternalPack pack) {
        BlobLib plugin = BlobLib.getInstance();
        this.pack = pack;
        // on startup, BetterModel reloads before the first tick, where BlobLib builds anyway
        if (!plugin.isEnabled() || !plugin.isLoaded())
            return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (BlobLibConfigManager.getInstance().isMergeBetterModelPack())
                plugin.buildResourcePack();
        });
    }

    /**
     * @return The resource pack BetterModel generated last, or null if it has not yet.
     */
    @Nullable
    public ExternalPack pack() {
        return pack;
    }
}

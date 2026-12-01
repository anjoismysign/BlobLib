package io.github.anjoismysign.bloblib.storage.centralization;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.message.BlobMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Reminds server admins on join that BlobLib assets are centralized inside
 * plugins/BlobLib, or that centralization is blocked by conflicting files.
 */
public class AssetCentralizationListener implements Listener {

    /**
     * The permission a player needs to be told about asset centralization on join.
     */
    public static final String PERMISSION = "bloblib.admin";

    private static final String NOTICE_KEY = "BlobLib.Centralized-Assets-Notice";
    private static final String BLOCKED_KEY = "BlobLib.Centralized-Assets-Blocked";

    private final BlobLib plugin = BlobLib.getInstance();

    public void reload() {
        HandlerList.unregisterAll(this);
        if (AssetCentralizer.INSTANCE.isConfigured())
            Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void handle(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission(PERMISSION))
            return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isConnected())
                return;
            AssetCentralizer centralizer = AssetCentralizer.INSTANCE;
            if (!centralizer.isConfigured())
                return;
            int conflicts = centralizer.getLastConflicts().size();
            String key = conflicts > 0 ? BLOCKED_KEY : NOTICE_KEY;
            @Nullable BlobMessage message = BlobMessage.by(key);
            if (message == null)
                return;
            @Nullable BlobMessage localized = message.localize(player.getLocale());
            if (localized == null)
                localized = message;
            localized.modder()
                    .replace("%amount%", String.valueOf(conflicts))
                    .get()
                    .toCommandSender(player);
        }, 40L);
    }
}

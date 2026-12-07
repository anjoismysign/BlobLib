package io.github.anjoismysign.bloblib.inventory.dialog;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.util.FormBuilder;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.geyser.api.GeyserApi;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

/**
 * Sends Geyser forms (see <a href="https://geysermc.org/wiki/geyser/forms">Geyser forms</a>)
 * to Bedrock players, through Floodgate if it is installed (the only way when Geyser runs on a proxy),
 * else through Geyser itself.
 * <p>
 * Neither is required: without them nobody is a Bedrock player and no form is sent.
 * Their classes are only touched once their plugin is known to be enabled.
 */
public final class BedrockForms {
    private static final String FLOODGATE = "floodgate";
    private static final String GEYSER = "Geyser-Spigot";

    private BedrockForms() {
    }

    /**
     * @param player the player
     * @return true if the player joined from Bedrock Edition through Geyser
     */
    public static boolean isBedrockPlayer(@NotNull Player player) {
        Objects.requireNonNull(player, "'player' cannot be null");
        UUID uuid = player.getUniqueId();
        if (isEnabled(FLOODGATE) && Floodgate.isBedrockPlayer(uuid))
            return true;
        return isEnabled(GEYSER) && Geyser.isBedrockPlayer(uuid);
    }

    /**
     * Sends a form to a Bedrock player.
     * Its result handlers run off the main thread: see {@link DialogMenu#runSync(Runnable)}.
     *
     * @param player  the player
     * @param builder the form
     * @return false if the form couldn't be sent, such as when the player isn't a Bedrock player
     */
    public static boolean send(@NotNull Player player, @NotNull FormBuilder<?, ?, ?> builder) {
        Objects.requireNonNull(player, "'player' cannot be null");
        Objects.requireNonNull(builder, "'builder' cannot be null");
        UUID uuid = player.getUniqueId();
        if (isEnabled(FLOODGATE) && Floodgate.isBedrockPlayer(uuid))
            return Floodgate.send(uuid, builder);
        if (isEnabled(GEYSER) && Geyser.isBedrockPlayer(uuid))
            return Geyser.send(uuid, builder);
        return false;
    }

    private static boolean isEnabled(@NotNull String plugin) {
        return Bukkit.getPluginManager().isPluginEnabled(plugin);
    }

    private static final class Floodgate {
        private static boolean isBedrockPlayer(@NotNull UUID uuid) {
            return FloodgateApi.getInstance().isFloodgatePlayer(uuid);
        }

        private static boolean send(@NotNull UUID uuid, @NotNull FormBuilder<?, ?, ?> builder) {
            return FloodgateApi.getInstance().sendForm(uuid, builder);
        }
    }

    private static final class Geyser {
        private static boolean isBedrockPlayer(@NotNull UUID uuid) {
            GeyserApi api = GeyserApi.api();
            return api != null && api.isBedrockPlayer(uuid);
        }

        private static boolean send(@NotNull UUID uuid, @NotNull FormBuilder<?, ?, ?> builder) {
            GeyserApi api = GeyserApi.api();
            return api != null && api.sendForm(uuid, builder);
        }
    }
}

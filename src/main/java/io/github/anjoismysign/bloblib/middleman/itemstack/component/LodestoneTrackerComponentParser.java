package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.LodestoneTracker;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:lodestone_tracker}: the lodestone a compass points to.
 * {@code Target} is optional (without it the compass spins); it has {@code Pos}
 * ({@code "x,y,z"} or a list) and {@code Dimension} (a world key such as
 * {@code minecraft:overworld}). {@code Tracked} defaults to true. If the
 * dimension's world is not loaded when the item is built, a warning is logged
 * and the compass gets no target.
 * <pre>{@code
 * LodestoneTracker:
 *   Target:
 *     Pos: "1,64,3"
 *     Dimension: "minecraft:overworld"
 *   Tracked: false
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class LodestoneTrackerComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection trackerSection = section.getConfigurationSection("LodestoneTracker");
        if (trackerSection == null)
            return;
        LodestoneTracker.Builder tracker = LodestoneTracker.lodestoneTracker();
        tracker.tracked(trackerSection.getBoolean("Tracked", true));
        ConfigurationSection targetSection = trackerSection.getConfigurationSection("Target");
        if (targetSection != null)
            tracker.location(location(targetSection));
        builder.data(DataComponentTypes.LODESTONE_TRACKER, tracker.build());
    }

    @Nullable
    private static Location location(@NotNull ConfigurationSection targetSection) {
        List<Integer> position = new ArrayList<>();
        if (targetSection.isList("Pos")) {
            position.addAll(targetSection.getIntegerList("Pos"));
        } else {
            String pos = targetSection.getString("Pos", "");
            try {
                for (String part : pos.split(",")) {
                    position.add(Integer.parseInt(part.trim()));
                }
            } catch (NumberFormatException exception) {
                throw new ConfigurationFieldException("'LodestoneTracker.Target.Pos' is not valid: " + pos);
            }
        }
        if (position.size() != 3)
            throw new ConfigurationFieldException("'LodestoneTracker.Target.Pos' needs three coordinates");
        @Nullable Key dimension = ParserSupport.getKey(targetSection, "Dimension");
        if (dimension == null)
            throw new ConfigurationFieldException("'LodestoneTracker.Target.Dimension' is not set");
        @Nullable World world = Bukkit.getWorld(new NamespacedKey(dimension.namespace(), dimension.value()));
        if (world == null) {
            BlobLib.getInstance().getLogger().warning("LodestoneTracker dimension '" + dimension.asString() + "' is not loaded; the compass has no target");
            return null;
        }
        return new Location(world, position.get(0), position.get(1), position.get(2));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var tracker = WriterSupport.data(itemStack, DataComponentTypes.LODESTONE_TRACKER);
        if (tracker == null)
            return;
        ConfigurationSection trackerSection = section.createSection("LodestoneTracker");
        trackerSection.set("Tracked", tracker.tracked());
        @Nullable Location location = tracker.location();
        if (location == null || location.getWorld() == null)
            return;
        ConfigurationSection targetSection = trackerSection.createSection("Target");
        targetSection.set("Pos", List.of(location.getBlockX(), location.getBlockY(), location.getBlockZ()));
        targetSection.set("Dimension", location.getWorld().getKey().asString());
    }
}

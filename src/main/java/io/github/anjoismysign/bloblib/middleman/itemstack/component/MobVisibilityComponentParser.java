package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.MobVisibility;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:mob_visibility}: how detectable the wearer is to some mobs.
 * {@code TargetingEntityTypes} (entity id, list of ids, or {@code #tag}) and
 * {@code Visibility} (0 to 10) are required.
 * <pre>{@code
 * MobVisibility:
 *   TargetingEntityTypes: "minecraft:skeleton"
 *   Visibility: 0.0
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class MobVisibilityComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection visibilitySection = section.getConfigurationSection("MobVisibility");
        if (visibilitySection == null)
            return;
        @Nullable RegistryKeySet<EntityType> targeting = ParserSupport.getKeySet(RegistryKey.ENTITY_TYPE, visibilitySection, "TargetingEntityTypes");
        @Nullable Float visibility = ParserSupport.getFloat(visibilitySection, "Visibility");
        if (targeting == null || visibility == null)
            throw new ConfigurationFieldException("'MobVisibility' needs both 'TargetingEntityTypes' and 'Visibility'");
        builder.data(DataComponentTypes.MOB_VISIBILITY, MobVisibility.mobVisibility(targeting, visibility));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var visibility = WriterSupport.data(itemStack, DataComponentTypes.MOB_VISIBILITY);
        if (visibility == null)
            return;
        ConfigurationSection visibilitySection = section.createSection("MobVisibility");
        visibilitySection.set("TargetingEntityTypes", WriterSupport.keySet(visibility.targetingEntityTypes()));
        visibilitySection.set("Visibility", (double) visibility.visibility());
    }
}

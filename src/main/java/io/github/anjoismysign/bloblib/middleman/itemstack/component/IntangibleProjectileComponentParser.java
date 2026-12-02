package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:intangible_projectile}: fired projectiles cannot be picked up
 * outside Creative mode.
 * <pre>{@code
 * IntangibleProjectile: true
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class IntangibleProjectileComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.getBoolean("IntangibleProjectile", false))
            builder.data(DataComponentTypes.INTANGIBLE_PROJECTILE);
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        if (WriterSupport.has(itemStack, DataComponentTypes.INTANGIBLE_PROJECTILE))
            section.set("IntangibleProjectile", true);
    }
}

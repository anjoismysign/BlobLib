package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:damage}: durability already lost.
 * <pre>{@code
 * Damage: 10
 * }</pre>
 */
public final class DamageComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.isInt("Damage"))
            return;
        int damage = section.getInt("Damage");
        if (damage < 0)
            throw new ConfigurationFieldException("'Damage' field is not a valid damage value");
        builder.damage(damage);
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.DAMAGE);
        if (v != null)
            section.set("Damage", v);
    }
}

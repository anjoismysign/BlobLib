package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:minimum_attack_charge}: attack indicator charge (0.0 to 1.0)
 * needed before the item can attack.
 * <pre>{@code
 * MinimumAttackCharge: 0.5
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class MinimumAttackChargeComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ParserSupport.readFloat(section, "MinimumAttackCharge", charge -> builder.data(DataComponentTypes.MINIMUM_ATTACK_CHARGE, charge));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.MINIMUM_ATTACK_CHARGE);
        if (v != null)
            section.set("MinimumAttackCharge", v.doubleValue());
    }
}

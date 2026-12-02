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
 * Item count (1 to 127).
 * <pre>{@code
 * Amount: 16
 * }</pre>
 */
public final class AmountComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.isInt("Amount"))
            return;
        int amount = section.getInt("Amount");
        if (amount < 1 || amount > 127)
            throw new ConfigurationFieldException("'Amount' field is not a valid amount");
        builder.amount(amount);
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        if (itemStack.getAmount() != 1)
            section.set("Amount", itemStack.getAmount());
    }
}

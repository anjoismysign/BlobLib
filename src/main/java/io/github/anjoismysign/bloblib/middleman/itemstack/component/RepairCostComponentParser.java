package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:repair_cost}: extra experience cost when used in an anvil.
 * <pre>{@code
 * RepairCost: 3
 * }</pre>
 */
public final class RepairCostComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.isInt("RepairCost"))
            return;
        int repairCost = section.getInt("RepairCost");
        if (repairCost < 0)
            throw new ConfigurationFieldException("'RepairCost' field is not a valid repair cost value");
        builder.repairCost(repairCost);
    }
}

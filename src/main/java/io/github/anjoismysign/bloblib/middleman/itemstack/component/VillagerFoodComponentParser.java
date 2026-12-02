package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.VillagerFood;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:villager_food}: villagers can pick up and eat the item.
 * The value (or {@code Nutrition}) is the nutrition it gives villagers (positive).
 * <pre>{@code
 * VillagerFood: 12
 *
 * VillagerFood:
 *   Nutrition: 12
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class VillagerFoodComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable Integer nutrition = section.isConfigurationSection("VillagerFood")
                ? ParserSupport.getInt(section.getConfigurationSection("VillagerFood"), "Nutrition")
                : ParserSupport.getInt(section, "VillagerFood");
        if (nutrition != null)
            builder.data(DataComponentTypes.VILLAGER_FOOD, VillagerFood.villagerFood(nutrition));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.VILLAGER_FOOD);
        if (v != null)
            section.set("VillagerFood", v.nutrition());
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.item.FoodProperties;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:food}: food stats restored on consumption.
 * Needs {@code Consumable} (or a vanilla food item) to be eaten.
 * <pre>{@code
 * Food:
 *   Nutrition: 4
 *   Saturation: 2.4
 *   CanAlwaysEat: false
 * }</pre>
 */
@SuppressWarnings("UnstableApiUsage")
public final class FoodComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection foodSection = section.getConfigurationSection("Food");
        if (foodSection == null)
            return;
        var properties = FoodProperties.food();
        if (foodSection.isInt("Nutrition"))
            properties.nutrition(foodSection.getInt("Nutrition"));
        if (foodSection.isDouble("Saturation"))
            properties.saturation((float) foodSection.getDouble("Saturation"));
        if (foodSection.isBoolean("CanAlwaysEat"))
            properties.canAlwaysEat(foodSection.getBoolean("CanAlwaysEat"));
        builder.food(properties.build());
    }
}

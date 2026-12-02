package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.item.FoodProperties;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;

/**
 * {@code minecraft:food}: food stats restored on consumption.
 * Needs {@code Consumable} (or a vanilla food item) to be eaten.
 * <ul>
 *     <li>{@code Nutrition}: food points restored, non-negative.</li>
 *     <li>{@code Saturation}: saturation restored. Whole numbers work too.</li>
 *     <li>{@code CanAlwaysEat}: edible when not hungry, defaults to false.</li>
 * </ul>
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
        @Nullable Float saturation = ParserSupport.getFloat(foodSection, "Saturation");
        if (saturation != null)
            properties.saturation(saturation);
        if (foodSection.isBoolean("CanAlwaysEat"))
            properties.canAlwaysEat(foodSection.getBoolean("CanAlwaysEat"));
        builder.food(properties.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var food = WriterSupport.data(itemStack, DataComponentTypes.FOOD);
        if (food == null)
            return;
        ConfigurationSection foodSection = section.createSection("Food");
        foodSection.set("Nutrition", food.nutrition());
        foodSection.set("Saturation", (double) food.saturation());
        foodSection.set("CanAlwaysEat", food.canAlwaysEat());
    }
}

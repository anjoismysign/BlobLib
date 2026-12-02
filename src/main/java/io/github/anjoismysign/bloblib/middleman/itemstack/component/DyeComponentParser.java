package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.DyeColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:dye}: the dye color this item acts as in recipes and interactions.
 * <pre>{@code
 * Dye: RED
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class DyeComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable String dye = section.getString("Dye");
        if (dye != null)
            builder.data(DataComponentTypes.DYE, ParserSupport.enumValue(DyeColor.class, dye, "Dye"));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.DYE);
        if (v != null)
            section.set("Dye", v.name());
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import org.bukkit.Color;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:dyed_color} on any item (unlike {@code Color}, which only
 * affects leather armor). Colors are written as in {@link ParserSupport#color}.
 * <pre>{@code
 * DyedColor: "#7FFF33"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class DyedColorComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable Color color = ParserSupport.getColor(section, "DyedColor");
        if (color != null)
            builder.data(DataComponentTypes.DYED_COLOR, DyedItemColor.dyedItemColor(color));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.DYED_COLOR);
        if (v != null)
            section.set("DyedColor", WriterSupport.color(v.color()));
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:tooltip_style}: namespaced id of the tooltip sprites
 * ({@code assets/<ns>/textures/gui/sprites/tooltip/<id>_background}).
 * <pre>{@code
 * TooltipStyle: "mypack:fancy"
 * }</pre>
 */
public final class TooltipStyleComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.isString("TooltipStyle"))
            return;
        builder.tooltipStyle(ParserSupport.key(section.getString("TooltipStyle"), "TooltipStyle"));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.TOOLTIP_STYLE);
        if (v != null)
            section.set("TooltipStyle", WriterSupport.key(v));
    }
}

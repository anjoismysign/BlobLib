package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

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
}

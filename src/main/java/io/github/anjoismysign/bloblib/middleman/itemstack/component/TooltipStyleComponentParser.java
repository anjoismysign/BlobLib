package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:tooltip_style}: namespaced id of the tooltip sprites.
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
        String tooltipStyle = section.getString("TooltipStyle");
        String[] split = tooltipStyle.split(":");
        if (split.length != 2)
            throw new ConfigurationFieldException("'TooltipStyle' field is not valid: " + tooltipStyle);
        builder.tooltipStyle(Key.key(split[0], split[1]));
    }
}

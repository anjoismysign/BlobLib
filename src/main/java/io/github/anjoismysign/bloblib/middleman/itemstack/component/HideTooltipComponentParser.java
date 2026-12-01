package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:tooltip_display} {@code hide_tooltip}: hides the whole tooltip.
 * When set, {@link ItemFlagsComponentParser} skips its default component hiding.
 * <pre>{@code
 * HideToolTip: true
 * }</pre>
 */
public final class HideTooltipComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isBoolean("HideToolTip") && section.getBoolean("HideToolTip"))
            builder.hideToolTip(true);
    }
}

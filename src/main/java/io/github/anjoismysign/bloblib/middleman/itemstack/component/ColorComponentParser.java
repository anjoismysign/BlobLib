package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackReader;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * Leather armor color ({@code minecraft:dyed_color} on leather armor only), as {@code R,G,B}.
 * <pre>{@code
 * Color: "255,0,0"
 * }</pre>
 */
public final class ColorComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isString("Color"))
            builder.color(ItemStackReader.parseColor(section.getString("Color")));
    }
}

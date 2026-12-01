package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:glider}: the item lets its wearer glide like an elytra.
 * <pre>{@code
 * Glider: true
 * }</pre>
 */
public final class GliderComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isBoolean("Glider") && section.getBoolean("Glider"))
            builder.glider();
    }
}

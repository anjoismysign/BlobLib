package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:unbreakable}.
 * <pre>{@code
 * Unbreakable: true
 * }</pre>
 */
public final class UnbreakableComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isBoolean("Unbreakable"))
            builder.unbreakable(section.getBoolean("Unbreakable"));
    }
}

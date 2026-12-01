package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:max_stack_size} (1 to 99).
 * <pre>{@code
 * MaxStackSize: 1
 * }</pre>
 */
public final class MaxStackSizeComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isInt("MaxStackSize"))
            builder.maxStackSize(section.getInt("MaxStackSize"));
    }
}

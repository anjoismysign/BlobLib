package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.jetbrains.annotations.Nullable;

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

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        if (WriterSupport.has(itemStack, DataComponentTypes.UNBREAKABLE))
            section.set("Unbreakable", true);
    }
}

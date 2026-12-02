package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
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

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        if (WriterSupport.has(itemStack, DataComponentTypes.GLIDER))
            section.set("Glider", true);
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Enchantable;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:enchantable}: enchantability in an enchanting table (positive).
 * <pre>{@code
 * Enchantable: 15
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class EnchantableComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable Integer value = section.isConfigurationSection("Enchantable")
                ? ParserSupport.getInt(section.getConfigurationSection("Enchantable"), "Value")
                : ParserSupport.getInt(section, "Enchantable");
        if (value != null)
            builder.data(DataComponentTypes.ENCHANTABLE, Enchantable.enchantable(value));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.ENCHANTABLE);
        if (v != null)
            section.set("Enchantable", v.value());
    }
}

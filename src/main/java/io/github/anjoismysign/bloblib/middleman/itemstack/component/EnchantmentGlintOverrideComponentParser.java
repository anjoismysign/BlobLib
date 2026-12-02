package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:enchantment_glint_override}.
 * <pre>{@code
 * EnchantmentGlintOverride: true
 * }</pre>
 */
public final class EnchantmentGlintOverrideComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isBoolean("EnchantmentGlintOverride"))
            builder.enchantmentGlintOverride(section.getBoolean("EnchantmentGlintOverride"));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
        if (v != null)
            section.set("EnchantmentGlintOverride", v);
    }
}

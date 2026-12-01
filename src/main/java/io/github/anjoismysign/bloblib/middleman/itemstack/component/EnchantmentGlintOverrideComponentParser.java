package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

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
}

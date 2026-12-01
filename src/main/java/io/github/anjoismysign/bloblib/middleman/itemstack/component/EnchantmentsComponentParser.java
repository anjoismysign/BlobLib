package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:enchantments}, as {@code enchantment,level} entries.
 * <pre>{@code
 * Enchantments:
 *   - "sharpness,5"
 *   - "minecraft:unbreaking,3"
 * }</pre>
 */
public final class EnchantmentsComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isList("Enchantments"))
            builder.deserializeAndEnchant(section.getStringList("Enchantments"));
    }
}

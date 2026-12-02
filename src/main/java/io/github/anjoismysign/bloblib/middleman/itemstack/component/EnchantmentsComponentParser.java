package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.jetbrains.annotations.Nullable;
import io.papermc.paper.registry.RegistryKey;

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

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var enchantments = WriterSupport.data(itemStack, DataComponentTypes.ENCHANTMENTS);
        if (enchantments == null || enchantments.enchantments().isEmpty())
            return;
        section.set("Enchantments", enchantments.enchantments().entrySet().stream()
                .map(entry -> WriterSupport.id(RegistryKey.ENCHANTMENT, entry.getKey()) + "," + entry.getValue())
                .toList());
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemEnchantments;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:stored_enchantments}: inactive enchantments held by an
 * enchanted book, as {@code enchantment,level} entries (like {@code Enchantments}).
 * <pre>{@code
 * StoredEnchantments:
 *   - "mending,1"
 *   - "minecraft:sharpness,5"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class StoredEnchantmentsComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.isList("StoredEnchantments"))
            return;
        ItemEnchantments.Builder enchantments = ItemEnchantments.itemEnchantments();
        for (String entry : section.getStringList("StoredEnchantments")) {
            String[] split = entry.split(",");
            if (split.length != 2)
                throw new ConfigurationFieldException("Invalid element inside 'StoredEnchantments': " + entry);
            Enchantment enchantment = ParserSupport.registryValue(RegistryKey.ENCHANTMENT, split[0].trim(), "StoredEnchantments");
            try {
                enchantments.add(enchantment, Integer.parseInt(split[1].trim()));
            } catch (NumberFormatException exception) {
                throw new ConfigurationFieldException("Invalid level inside 'StoredEnchantments': " + entry);
            }
        }
        builder.data(DataComponentTypes.STORED_ENCHANTMENTS, enchantments.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var enchantments = WriterSupport.data(itemStack, DataComponentTypes.STORED_ENCHANTMENTS);
        if (enchantments == null || enchantments.enchantments().isEmpty())
            return;
        section.set("StoredEnchantments", enchantments.enchantments().entrySet().stream()
                .map(entry -> WriterSupport.id(RegistryKey.ENCHANTMENT, entry.getKey()) + "," + entry.getValue())
                .toList());
    }
}

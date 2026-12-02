package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemRarity;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:rarity}: COMMON, UNCOMMON, RARE or EPIC (case-insensitive).
 * <pre>{@code
 * Rarity: EPIC
 * }</pre>
 */
public final class RarityComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isString("Rarity"))
            builder.rarity(ParserSupport.enumValue(ItemRarity.class, section.getString("Rarity"), "Rarity"));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.RARITY);
        if (v != null)
            section.set("Rarity", v.name());
    }
}

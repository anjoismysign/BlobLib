package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemRarity;
import org.jetbrains.annotations.NotNull;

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
}

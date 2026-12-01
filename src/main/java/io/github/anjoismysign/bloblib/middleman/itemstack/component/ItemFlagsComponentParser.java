package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * Tooltip flags. Unless {@code HideToolTip} is set, the tooltips of attribute
 * modifiers, enchantments, can_break, can_place_on, potion contents, potion
 * duration scale, dyed color, trim, unbreakable and stored enchantments are
 * hidden by default. {@code ShowAllItemFlags: true} shows them again, and
 * {@code ItemFlags} adds Bukkit {@link org.bukkit.inventory.ItemFlag}s.
 * <pre>{@code
 * ShowAllItemFlags: true
 * ItemFlags:
 *   - HIDE_ENCHANTS
 * }</pre>
 */
public final class ItemFlagsComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        boolean hideToolTip = section.isBoolean("HideToolTip") && section.getBoolean("HideToolTip");
        if (!hideToolTip) {
            builder.hideAll();
            if (section.getBoolean("ShowAllItemFlags", false))
                builder.showAll();
        }
        if (section.isList("ItemFlags"))
            builder.deserializeAndFlag(section.getStringList("ItemFlags"));
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:item_model}: id of the item model definition.
 * <pre>{@code
 * ItemModel: "mypack:ruby_sword"
 * }</pre>
 */
public final class ItemModelComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.isString("ItemModel"))
            return;
        String[] split = section.getString("ItemModel").split(":");
        if (split.length > 1)
            builder.itemModel(new NamespacedKey(split[0], split[1]));
    }
}

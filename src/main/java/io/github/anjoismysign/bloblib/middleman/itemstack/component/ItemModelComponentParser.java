package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:item_model}: id of the item model definition. Without a namespace, {@code minecraft} is used.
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
        Key key = ParserSupport.key(section.getString("ItemModel"), "ItemModel");
        builder.itemModel(new NamespacedKey(key.namespace(), key.value()));
    }
}

package io.github.anjoismysign.bloblib.middleman.itemsadder;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class IANotFound implements ItemsAdderMiddleman {
    @Override
    public @NotNull ItemStack itemStackOfCustomStack(@NotNull String namespacedId) {
        return ItemStackBuilder.build(Material.POISONOUS_POTATO).itemName("&cItemsAdder{"+namespacedId+"}").build();
    }

    @Override
    public @Nullable String customStackId(@NotNull ItemStack itemStack) {
        return null;
    }
}

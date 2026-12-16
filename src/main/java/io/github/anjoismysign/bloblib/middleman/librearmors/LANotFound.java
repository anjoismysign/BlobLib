package io.github.anjoismysign.bloblib.middleman.librearmors;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class LANotFound implements LibreArmorsMiddleman {
    @Override
    public @NotNull ItemStack itemStackOfPiece(@NotNull String pieceId) {
        return ItemStackBuilder.build(Material.POISONOUS_POTATO).itemName("&cLibreArmors{" + pieceId + "}").build();
    }

    @Override
    public @Nullable String pieceId(@NotNull ItemStack itemStack) {
        return null;
    }
}

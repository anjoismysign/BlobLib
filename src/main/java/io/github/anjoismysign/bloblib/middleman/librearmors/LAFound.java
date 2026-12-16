package io.github.anjoismysign.bloblib.middleman.librearmors;

import io.github.aceonion.librearmors.api.LibreArmorsApi;
import io.github.aceonion.librearmors.api.PieceInfo;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class LAFound implements LibreArmorsMiddleman {

    @Nullable
    private static LibreArmorsApi api() {
        return Bukkit.getServicesManager().load(LibreArmorsApi.class);
    }

    @Override
    public @NotNull ItemStack itemStackOfPiece(@NotNull String pieceId) {
        @Nullable LibreArmorsApi api = api();
        @Nullable ItemStack itemStack = api == null ? null : api.createItem(pieceId);
        if (itemStack == null)
            return ItemStackBuilder.build(Material.POISONOUS_POTATO).itemName("&4[MISSING]&cLibreArmors{" + pieceId + "}").build();
        return itemStack;
    }

    @Override
    public @Nullable String pieceId(@NotNull ItemStack itemStack) {
        @Nullable LibreArmorsApi api = api();
        if (api == null || itemStack.isEmpty())
            return null;
        @Nullable PieceInfo piece = api.getPiece(itemStack);
        return piece == null ? null : piece.id();
    }
}

package io.github.anjoismysign.bloblib.middleman.librearmors;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Reads LibreArmors pieces, such as {@code Material: LA-<set>_<helmet|chestplate|leggings|boots>}.
 * Only {@link LAFound} touches LibreArmors' classes.
 */
public interface LibreArmorsMiddleman {

    String PLUGIN_NAME = "LibreArmors";

    static LibreArmorsMiddleman getInstance() {
        if (Bukkit.getPluginManager().isPluginEnabled(PLUGIN_NAME))
            return new LAFound();
        return new LANotFound();
    }

    /**
     * Creates a LibreArmors piece, as '/librearmors give' does.
     *
     * @param pieceId The piece id, such as 'example_knight_chestplate'
     * @return The piece, or a placeholder item if LibreArmors is missing or it has no such piece
     */
    @NotNull
    ItemStack itemStackOfPiece(@NotNull String pieceId);

    /**
     * Gets the id of the LibreArmors piece an ItemStack is.
     *
     * @param itemStack The ItemStack to check
     * @return The piece id, or null if it is not a LibreArmors piece
     */
    @Nullable
    String pieceId(@NotNull ItemStack itemStack);
}

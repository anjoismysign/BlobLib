package io.github.anjoismysign.bloblib.middleman.itemsadder;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface ItemsAdderMiddleman {

    static ItemsAdderMiddleman getInstance(){
        boolean isEnabled = Bukkit.getPluginManager().isPluginEnabled("ItemsAdder");
        if (isEnabled){
            return new IAFound();
        } else {
            return new IANotFound();
        }
    }

    @NotNull
    ItemStack itemStackOfCustomStack(@NotNull String namespacedId);

    /**
     * Gets the namespaced id of the ItemsAdder custom item an ItemStack is.
     *
     * @param itemStack The ItemStack to check
     * @return The namespaced id, or null if it is not an ItemsAdder item
     */
    @Nullable
    String customStackId(@NotNull ItemStack itemStack);

}

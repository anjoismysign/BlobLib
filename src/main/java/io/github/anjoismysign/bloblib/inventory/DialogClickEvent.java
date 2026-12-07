package io.github.anjoismysign.bloblib.inventory;

import io.github.anjoismysign.bloblib.BlobLib;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MenuType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * A click on a button of a {@link SharableInventory} that is shown as a dialog.
 * <p>
 * No inventory was clicked, so this event is never fired through Bukkit's event bus:
 * BlobLib only hands it to the handlers registered in the inventory's {@link InventoryDataRegistry},
 * so that handlers written for inventories keep working, such as
 * {@code Player player = (Player) event.getWhoClicked();}.
 * <p>
 * It is a left click on the first slot of the clicked button. The items it reads and writes
 * are those of the {@link SharableInventory}, which is what the dialog shows.
 * There is no cursor: {@link #getCursor()} is always empty and {@link #setCursor(ItemStack)} does nothing.
 */
public final class DialogClickEvent extends BlobInventoryClickEvent {
    @NotNull
    private final SharableInventory<?> sharableInventory;

    /**
     * Builds the click of a player on a button of an inventory that is shown as a dialog.
     *
     * @param player            the player who clicked
     * @param sharableInventory the inventory the dialog shows
     * @param slot              the slot of the clicked button
     * @return the click event
     */
    @NotNull
    public static DialogClickEvent of(@NotNull Player player,
                                      @NotNull SharableInventory<?> sharableInventory,
                                      int slot) {
        Objects.requireNonNull(player, "'player' cannot be null");
        Objects.requireNonNull(sharableInventory, "'sharableInventory' cannot be null");
        return new DialogClickEvent(view(player, sharableInventory), sharableInventory, slot);
    }

    /**
     * A view made by the server, bound to the player but never opened,
     * so that everything the event reads from its view (such as who clicked) is right.
     */
    @NotNull
    static InventoryView view(@NotNull Player player,
                              @NotNull SharableInventory<?> sharableInventory) {
        MenuType.Typed<InventoryView, ?> menuType = switch (Math.clamp(sharableInventory.getSize() / 9, 1, 6)) {
            case 1 -> MenuType.GENERIC_9X1;
            case 2 -> MenuType.GENERIC_9X2;
            case 3 -> MenuType.GENERIC_9X3;
            case 4 -> MenuType.GENERIC_9X4;
            case 5 -> MenuType.GENERIC_9X5;
            default -> MenuType.GENERIC_9X6;
        };
        return menuType.create(player, Component.empty());
    }

    private DialogClickEvent(@NotNull InventoryView view,
                             @NotNull SharableInventory<?> sharableInventory,
                             int slot) {
        super(view, InventoryType.SlotType.CONTAINER, slot, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        this.sharableInventory = sharableInventory;
    }

    /**
     * @return the inventory the dialog shows
     */
    @NotNull
    public SharableInventory<?> getSharableInventory() {
        return sharableInventory;
    }

    @Override
    @NotNull
    public Inventory getInventory() {
        return sharableInventory.getInventory();
    }

    @Override
    @NotNull
    public Inventory getClickedInventory() {
        return sharableInventory.getInventory();
    }

    @Override
    @Nullable
    public ItemStack getCurrentItem() {
        return sharableInventory.getInventory().getItem(getRawSlot());
    }

    @Override
    public void setCurrentItem(@Nullable ItemStack item) {
        sharableInventory.getInventory().setItem(getRawSlot(), item);
    }

    @Override
    @NotNull
    public ItemStack getCursor() {
        return ItemStack.empty();
    }

    /**
     * Does nothing: a dialog has no cursor, and the player's own cursor is left untouched.
     */
    @Override
    public void setCursor(@Nullable ItemStack stack) {
        BlobLib.getInstance().getLogger().warning("A handler of '" + sharableInventory.getKey()
                + "' tried to set the cursor, but it's shown as a dialog, which has no cursor. Ignored.");
    }
}

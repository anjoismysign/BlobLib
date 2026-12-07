package io.github.anjoismysign.bloblib.inventory;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * The closing of a {@link SharableInventory} that is shown as a dialog.
 * <p>
 * Like {@link DialogClickEvent}, it is never fired through Bukkit's event bus:
 * BlobLib only hands it to the close events registered in the inventory's {@link InventoryDataRegistry}.
 */
public final class DialogCloseEvent extends InventoryCloseEvent {
    @NotNull
    private final SharableInventory<?> sharableInventory;

    @NotNull
    public static DialogCloseEvent of(@NotNull Player player,
                                      @NotNull SharableInventory<?> sharableInventory) {
        Objects.requireNonNull(player, "'player' cannot be null");
        Objects.requireNonNull(sharableInventory, "'sharableInventory' cannot be null");
        return new DialogCloseEvent(player, sharableInventory);
    }

    private DialogCloseEvent(@NotNull Player player,
                             @NotNull SharableInventory<?> sharableInventory) {
        super(DialogClickEvent.view(player, sharableInventory), Reason.PLAYER);
        this.sharableInventory = sharableInventory;
    }

    /**
     * @return the inventory the dialog showed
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
}

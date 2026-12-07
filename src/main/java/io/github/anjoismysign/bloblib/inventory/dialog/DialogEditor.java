package io.github.anjoismysign.bloblib.inventory.dialog;

import io.github.anjoismysign.bloblib.inventory.SharableInventory;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Lets a player edit a collection of elements through dialogs:
 * the dialog counterpart of {@link io.github.anjoismysign.bloblib.inventory.BlobEditor}.
 * <p>
 * The editor lists the elements, and offers to add one (selected from the add collection),
 * to remove one (selected from the collection itself) and, if set, to return.
 * After adding or removing, the editor is shown again.
 * Its title, and the labels of its 'Add-Element', 'Remove-Element', 'Return' and 'Close' buttons,
 * come from the inventory it stands for. The 'Close' button is only shown if there is
 * something to consume when closing.
 *
 * @param <T> the type of the elements
 */
public final class DialogEditor<T> {
    @NotNull
    private final SharableInventory<?> inventory;
    @NotNull
    private final Player player;
    @NotNull
    private final Supplier<? extends Collection<T>> addCollection;
    @NotNull
    private final Consumer<T> onAdd;
    @Nullable
    private final Function<T, ItemStack> addDisplay;
    @NotNull
    private final Supplier<? extends Collection<T>> viewCollection;
    @NotNull
    private final Function<T, ItemStack> removeDisplay;
    @NotNull
    private final Consumer<T> onRemove;
    @Nullable
    private final Consumer<Player> onReturn;
    @Nullable
    private final Consumer<Player> onClose;
    @Nullable
    private final String clickSound;

    /**
     * Shows the player a dialog to edit a collection of elements.
     *
     * @param inventory      the inventory the dialog stands for
     * @param player         the player
     * @param addCollection  the elements that can be added
     * @param onAdd          what's consumed when an element is added
     * @param addDisplay     the item that shows an element to add, if null its toString() is shown
     * @param viewCollection the elements being edited
     * @param removeDisplay  the item that shows an element being edited
     * @param onRemove       what's consumed when an element is removed
     * @param onReturn       what's consumed when the player returns, if null there's no return button
     * @param onClose        what's consumed when the player leaves the dialog, if null there's no close button
     * @param clickSound     the sound played when an element is selected, if null 'Builder.Button-Click'
     * @param <T>            the type of the elements
     */
    public static <T> void edit(@NotNull SharableInventory<?> inventory,
                                @NotNull Player player,
                                @NotNull Supplier<? extends Collection<T>> addCollection,
                                @NotNull Consumer<T> onAdd,
                                @Nullable Function<T, ItemStack> addDisplay,
                                @NotNull Supplier<? extends Collection<T>> viewCollection,
                                @NotNull Function<T, ItemStack> removeDisplay,
                                @NotNull Consumer<T> onRemove,
                                @Nullable Consumer<Player> onReturn,
                                @Nullable Consumer<Player> onClose,
                                @Nullable String clickSound) {
        new DialogEditor<>(inventory, player, addCollection, onAdd, addDisplay,
                viewCollection, removeDisplay, onRemove, onReturn, onClose, clickSound)
                .show();
    }

    private DialogEditor(@NotNull SharableInventory<?> inventory,
                         @NotNull Player player,
                         @NotNull Supplier<? extends Collection<T>> addCollection,
                         @NotNull Consumer<T> onAdd,
                         @Nullable Function<T, ItemStack> addDisplay,
                         @NotNull Supplier<? extends Collection<T>> viewCollection,
                         @NotNull Function<T, ItemStack> removeDisplay,
                         @NotNull Consumer<T> onRemove,
                         @Nullable Consumer<Player> onReturn,
                         @Nullable Consumer<Player> onClose,
                         @Nullable String clickSound) {
        this.inventory = Objects.requireNonNull(inventory, "'inventory' cannot be null");
        this.player = Objects.requireNonNull(player, "'player' cannot be null");
        this.addCollection = Objects.requireNonNull(addCollection, "'addCollection' cannot be null");
        this.onAdd = Objects.requireNonNull(onAdd, "'onAdd' cannot be null");
        this.addDisplay = addDisplay;
        this.viewCollection = Objects.requireNonNull(viewCollection, "'viewCollection' cannot be null");
        this.removeDisplay = Objects.requireNonNull(removeDisplay, "'removeDisplay' cannot be null");
        this.onRemove = Objects.requireNonNull(onRemove, "'onRemove' cannot be null");
        this.onReturn = onReturn;
        this.onClose = onClose;
        this.clickSound = clickSound;
    }

    private void show() {
        if (!player.isConnected())
            return;
        DialogMenu menu = DialogMenu.ofLegacyTitle(inventory.getTitle(), inventory.getDialogColumns());
        List<Component> labels = viewCollection.get().stream()
                .map(element -> {
                    @Nullable ItemStack itemStack = removeDisplay.apply(element);
                    return itemStack == null || itemStack.isEmpty()
                            ? Component.text(String.valueOf(element))
                            : DialogMenu.label(itemStack);
                })
                .toList();
        if (!labels.isEmpty()) {
            menu.addBodyText(Component.join(JoinConfiguration.newlines(), labels));
        }
        menu.add(new DialogMenu.Entry(
                DialogMenu.buttonLabel(inventory, "Add-Element", Component.text("+")),
                null,
                () -> DialogSelector.select(inventory, player, addCollection,
                        element -> {
                            onAdd.accept(element);
                            show();
                        },
                        addDisplay, ignored -> show(), onClose, clickSound)));
        menu.add(new DialogMenu.Entry(
                DialogMenu.buttonLabel(inventory, "Remove-Element", Component.text("-")),
                null,
                () -> DialogSelector.select(inventory, player, viewCollection,
                        element -> {
                            onRemove.accept(element);
                            show();
                        },
                        removeDisplay, ignored -> show(), onClose, clickSound)));
        if (onReturn != null)
            menu.add(new DialogMenu.Entry(
                    DialogMenu.buttonLabel(inventory, "Return", Component.translatable("gui.back", "Back")),
                    null,
                    () -> onReturn.accept(player)));
        if (onClose != null) {
            menu.add(new DialogMenu.Entry(
                    DialogMenu.buttonLabel(inventory, "Close", Component.translatable("gui.cancel", "Cancel")),
                    null,
                    () -> onClose.accept(player)));
        }
        menu.onDismiss(onClose == null ? null : () -> onClose.accept(player));
        menu.show(player);
    }
}

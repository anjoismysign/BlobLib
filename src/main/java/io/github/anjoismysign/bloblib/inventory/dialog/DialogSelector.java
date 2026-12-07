package io.github.anjoismysign.bloblib.inventory.dialog;

import io.github.anjoismysign.bloblib.api.BlobLibSoundAPI;
import io.github.anjoismysign.bloblib.inventory.SharableInventory;
import io.github.anjoismysign.bloblib.message.BlobSound;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Makes a player select an element from a list through a dialog:
 * the dialog counterpart of {@link io.github.anjoismysign.bloblib.inventory.BlobSelector}.
 * <p>
 * The dialog reads like the inventory it stands for: its title, and the labels of its
 * 'Return', 'Previous-Page', 'Next-Page' and 'Close' buttons, come from that inventory.
 * The 'Close' button is only shown if there is something to consume when closing.
 *
 * @param <T> the type of the elements
 */
public final class DialogSelector<T> {
    /**
     * A dialog scrolls, so a page holds many more elements than an inventory.
     */
    public static final int ELEMENTS_PER_PAGE = 54;
    public static final String DEFAULT_CLICK_SOUND = "Builder.Button-Click";

    @NotNull
    private final SharableInventory<?> inventory;
    @NotNull
    private final Player player;
    @NotNull
    private final Supplier<? extends Collection<T>> elements;
    @NotNull
    private final Consumer<T> onSelect;
    @Nullable
    private final Function<T, ItemStack> display;
    @Nullable
    private final Consumer<Player> onReturn;
    @Nullable
    private final Consumer<Player> onClose;
    @NotNull
    private final String clickSound;

    /**
     * Shows the player a dialog to select an element from.
     *
     * @param inventory  the inventory the dialog stands for
     * @param player     the player
     * @param elements   the elements to select from, read each time a page is shown
     * @param onSelect   what's consumed when an element is selected
     * @param display    the item that shows an element, if null the element's toString() is shown
     * @param onReturn   what's consumed when the player returns, if null there's no return button
     * @param onClose    what's consumed when the player leaves the dialog without selecting,
     *                   if null there's no close button
     * @param clickSound the sound played when an element is selected, if null 'Builder.Button-Click'
     * @param <T>        the type of the elements
     */
    public static <T> void select(@NotNull SharableInventory<?> inventory,
                                  @NotNull Player player,
                                  @NotNull Supplier<? extends Collection<T>> elements,
                                  @NotNull Consumer<T> onSelect,
                                  @Nullable Function<T, ItemStack> display,
                                  @Nullable Consumer<Player> onReturn,
                                  @Nullable Consumer<Player> onClose,
                                  @Nullable String clickSound) {
        new DialogSelector<>(inventory, player, elements, onSelect, display, onReturn, onClose, clickSound)
                .show(1);
    }

    private DialogSelector(@NotNull SharableInventory<?> inventory,
                           @NotNull Player player,
                           @NotNull Supplier<? extends Collection<T>> elements,
                           @NotNull Consumer<T> onSelect,
                           @Nullable Function<T, ItemStack> display,
                           @Nullable Consumer<Player> onReturn,
                           @Nullable Consumer<Player> onClose,
                           @Nullable String clickSound) {
        this.inventory = Objects.requireNonNull(inventory, "'inventory' cannot be null");
        this.player = Objects.requireNonNull(player, "'player' cannot be null");
        this.elements = Objects.requireNonNull(elements, "'elements' cannot be null");
        this.onSelect = Objects.requireNonNull(onSelect, "'onSelect' cannot be null");
        this.display = display;
        this.onReturn = onReturn;
        this.onClose = onClose;
        this.clickSound = clickSound == null ? DEFAULT_CLICK_SOUND : clickSound;
    }

    private void show(int page) {
        if (!player.isConnected()) {
            return;
        }
        List<T> list = new ArrayList<>(elements.get());
        int totalPages = Math.max(1, (int) Math.ceil(list.size() / (double) ELEMENTS_PER_PAGE));
        int current = Math.clamp(page, 1, totalPages);
        int start = (current - 1) * ELEMENTS_PER_PAGE;
        int end = Math.min(list.size(), start + ELEMENTS_PER_PAGE);

        DialogMenu menu = DialogMenu.ofLegacyTitle(inventory.getTitle(), inventory.getDialogColumns());
        for (T element : list.subList(start, end)) {
            menu.add(entry(element));
        }
        if (current > 1) {
            menu.add(new DialogMenu.Entry(
                    DialogMenu.buttonLabel(inventory, "Previous-Page", Component.translatable("spectatorMenu.previous_page", "Previous Page")),
                    null,
                    () -> show(current - 1)));
        }
        if (current < totalPages) {
            menu.add(new DialogMenu.Entry(
                    DialogMenu.buttonLabel(inventory, "Next-Page", Component.translatable("spectatorMenu.next_page", "Next Page")),
                    null,
                    () -> show(current + 1)));
        }
        if (onReturn != null) {
            menu.add(new DialogMenu.Entry(
                    DialogMenu.buttonLabel(inventory, "Return", Component.translatable("gui.back", "Back")),
                    null,
                    () -> onReturn.accept(player)));
        }
        if (onClose != null) {
            menu.add(new DialogMenu.Entry(
                    DialogMenu.buttonLabel(inventory, "Close", Component.translatable("gui.cancel", "Cancel")),
                    null,
                    () -> onClose.accept(player)));
        }
        menu.onDismiss(onClose == null ? null : () -> onClose.accept(player));
        menu.show(player);
    }

    @NotNull
    private DialogMenu.Entry entry(@NotNull T element) {
        Runnable onClick = () -> {
            if (!player.isConnected())
                return;
            @Nullable BlobSound sound = BlobLibSoundAPI.getInstance().getSound(clickSound);
            if (sound != null)
                sound.handle(player);
            onSelect.accept(element);
        };
        @Nullable ItemStack itemStack = display == null ? null : display.apply(element);
        if (itemStack == null || itemStack.isEmpty())
            return new DialogMenu.Entry(Component.text(String.valueOf(element)), null, onClick);
        return DialogMenu.Entry.ofItem(itemStack, onClick);
    }
}

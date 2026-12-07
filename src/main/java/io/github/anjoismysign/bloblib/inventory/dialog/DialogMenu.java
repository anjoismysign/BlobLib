package io.github.anjoismysign.bloblib.inventory.dialog;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.inventory.InventoryButton;
import io.github.anjoismysign.bloblib.inventory.InventoryForm;
import io.github.anjoismysign.bloblib.inventory.SharableInventory;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemForm;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A menu of buttons shown as a dialog: the common ground of every BlobLib dialog.
 * <p>
 * Bedrock players (see {@link BedrockForms}) are shown it as a Geyser simple form instead:
 * the body becomes the form's content and each button a form button (its tooltip's first line under its label).
 * A menu made from an inventory ({@link #ofInventory}) takes the form's title and content from its
 * 'Form' section (see {@link InventoryForm}), and a button made from an item ({@link Entry#ofItem})
 * its label, tooltip and image from the item's 'Form' (see {@link ItemForm}).
 * <p>
 * A menu has no exit button of its own: whoever builds it adds one as an {@link Entry} if it needs one.
 * <p>
 * Every callback runs on the main thread, and a shown menu is acted on once
 * (one of its buttons, or its dismissal): a menu that should stay open after a click shows itself again.
 */
public final class DialogMenu {
    private static final ClickCallback.Options CALLBACK_OPTIONS = ClickCallback.Options.builder()
            .uses(1)
            .lifetime(Duration.ofMinutes(30))
            .build();

    @NotNull
    private final Component title;
    private final int columns;
    private final List<Entry> entries;
    private final List<DialogBody> body;
    /**
     * The body as text, for forms, which can't show items.
     */
    private final List<Component> formBody;
    @Nullable
    private Runnable onDismiss;
    /**
     * The title of the form, in place of {@link #title}, with legacy color codes (§).
     */
    @Nullable
    private String formTitle;
    /**
     * The lines above the form's buttons, before the body, with legacy color codes (§).
     */
    @Nullable
    private List<String> formContent;

    /**
     * A button of a menu.
     *
     * @param label   the text on the button
     * @param tooltip the text shown when hovering the button, if any
     * @param onClick what happens when the button is clicked
     * @param form    how the button reads on a Bedrock form, in place of its label and tooltip
     */
    public record Entry(@NotNull Component label,
                        @Nullable Component tooltip,
                        @NotNull Runnable onClick,
                        @NotNull ItemForm form) {
        public Entry {
            Objects.requireNonNull(label, "'label' cannot be null");
            Objects.requireNonNull(onClick, "'onClick' cannot be null");
            Objects.requireNonNull(form, "'form' cannot be null");
        }

        /**
         * A button that reads the same on a Bedrock form.
         */
        public Entry(@NotNull Component label,
                     @Nullable Component tooltip,
                     @NotNull Runnable onClick) {
            this(label, tooltip, onClick, ItemForm.NONE);
        }

        /**
         * A button that reads like the item: its name is the label, its lore the tooltip,
         * and its 'Form' how it reads on a Bedrock form.
         *
         * @param itemStack the item
         * @param onClick   what happens when the button is clicked
         * @return the button
         */
        @NotNull
        public static Entry ofItem(@NotNull ItemStack itemStack,
                                   @NotNull Runnable onClick) {
            return new Entry(DialogMenu.label(itemStack), DialogMenu.tooltip(itemStack), onClick, ItemForm.of(itemStack));
        }
    }

    @NotNull
    public static DialogMenu of(@NotNull Component title, int columns) {
        return new DialogMenu(title, columns);
    }

    /**
     * @param legacyTitle a title with legacy color codes (§), such as an inventory's
     * @param columns     the columns the buttons are laid out in
     * @return a new menu
     */
    @NotNull
    public static DialogMenu ofLegacyTitle(@NotNull String legacyTitle, int columns) {
        return new DialogMenu(LegacyComponentSerializer.legacySection().deserialize(legacyTitle), columns);
    }

    /**
     * A menu that stands for an inventory: its title and columns, and the title and content
     * its 'Form' section sets for Bedrock players.
     *
     * @param inventory the inventory
     * @return a new menu
     */
    @NotNull
    public static DialogMenu ofInventory(@NotNull SharableInventory<?> inventory) {
        Objects.requireNonNull(inventory, "'inventory' cannot be null");
        InventoryForm form = inventory.getForm();
        return ofLegacyTitle(inventory.getTitle(), inventory.getDialogColumns())
                .formTitle(form.title())
                .formContent(form.content());
    }

    private DialogMenu(@NotNull Component title, int columns) {
        this.title = Objects.requireNonNull(title, "'title' cannot be null");
        this.columns = Math.max(1, columns);
        this.entries = new ArrayList<>();
        this.body = new ArrayList<>();
        this.formBody = new ArrayList<>();
    }

    @NotNull
    public DialogMenu add(@NotNull Entry entry) {
        entries.add(Objects.requireNonNull(entry, "'entry' cannot be null"));
        return this;
    }

    /**
     * Shows an item above the buttons, which can't be clicked.
     */
    @NotNull
    public DialogMenu addBodyItem(@NotNull ItemStack itemStack) {
        body.add(DialogBody.item(itemStack).showTooltip(true).build());
        formBody.add(label(itemStack));
        return this;
    }

    /**
     * Shows text above the buttons.
     */
    @NotNull
    public DialogMenu addBodyText(@NotNull Component text) {
        body.add(DialogBody.plainMessage(text));
        formBody.add(text);
        return this;
    }

    /**
     * Sets the title of the menu on Bedrock forms.
     *
     * @param formTitle the title, with legacy color codes (§), or null to use the menu's title
     */
    @NotNull
    public DialogMenu formTitle(@Nullable String formTitle) {
        this.formTitle = formTitle;
        return this;
    }

    /**
     * Sets the text above the buttons of the menu on Bedrock forms, before its body if any.
     *
     * @param formContent the lines, with legacy color codes (§), or null for none
     */
    @NotNull
    public DialogMenu formContent(@Nullable List<String> formContent) {
        this.formContent = formContent;
        return this;
    }

    /**
     * Sets what happens when the player closes the menu without clicking any of its buttons.
     * Only Bedrock forms report it: a Java client closes a dialog with Escape without telling the server.
     * This adds no button.
     *
     * @param onDismiss what happens, if anything
     */
    @NotNull
    public DialogMenu onDismiss(@Nullable Runnable onDismiss) {
        this.onDismiss = onDismiss;
        return this;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /**
     * Shows the menu to the player.
     * A Java player is shown a menu without buttons as a notice, whose only button is the client's own "OK".
     *
     * @param player the player
     */
    public void show(@NotNull Player player) {
        Objects.requireNonNull(player, "'player' cannot be null");
        // A shown menu is acted on once: replaying another of its buttons afterwards does nothing.
        AtomicBoolean acted = new AtomicBoolean();
        Runnable dismiss = onDismiss == null ? () -> {
        } : onDismiss;
        if (BedrockForms.isBedrockPlayer(player)) {
            leaveScreen(player);
            if (MenuForm.send(player, title, formTitle, formContent, formBody, List.copyOf(entries),
                    runnable -> once(acted, runnable), dismiss)) {
                return;
            }
            // Couldn't be sent as a form: Geyser shows dialogs as forms of its own, so fall back to the dialog.
        }
        List<ActionButton> buttons = entries.stream()
                .map(entry -> ActionButton.builder(entry.label())
                        .tooltip(entry.tooltip())
                        .action(callback(acted, entry.onClick()))
                        .build())
                .toList();
        Dialog dialog = Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(title)
                        .canCloseWithEscape(true)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .body(body)
                        .build())
                .type(buttons.isEmpty()
                        ? DialogType.notice()
                        : DialogType.multiAction(buttons)
                        .columns(columns)
                        .build()));
        leaveScreen(player);
        player.showDialog(dialog);
    }

    /**
     * Leaves whatever the player is looking at, before a dialog or a form is shown.
     */
    private static void leaveScreen(@NotNull Player player) {
        // The client goes back to the screen a dialog was shown over once the dialog closes:
        // an inventory left open would come back when leaving the dialog. Close it first,
        // so its close events run now, the same as opening another inventory would.
        // Bedrock clients can't show a form over an inventory at all.
        if (player.getOpenInventory().getType() != InventoryType.CRAFTING)
            player.closeInventory(InventoryCloseEvent.Reason.OPEN_NEW);
        BlobLib.getInstance().getInventoryTrackerManager().getDialogs().onDialogShown(player);
    }

    static void once(@NotNull AtomicBoolean acted, @NotNull Runnable runnable) {
        if (acted.compareAndSet(false, true))
            runSync(runnable);
    }

    @NotNull
    private static DialogAction callback(@NotNull AtomicBoolean acted,
                                         @NotNull Runnable runnable) {
        return DialogAction.customClick((response, audience) -> once(acted, runnable), CALLBACK_OPTIONS);
    }

    /**
     * Runs on the main thread: right away if already on it, else on the next tick.
     */
    public static void runSync(@NotNull Runnable runnable) {
        if (Bukkit.isPrimaryThread()) {
            runnable.run();
            return;
        }
        Bukkit.getScheduler().runTask(BlobLib.getInstance(), runnable);
    }

    /**
     * The label of a button of an inventory, so that a dialog reads like the inventory it stands for,
     * in the player's locale.
     *
     * @param inventory the inventory
     * @param key       the key of the button
     * @param fallback  the label if the inventory has no such button, or it shows no item
     * @return the label
     */
    @NotNull
    public static Component buttonLabel(@NotNull SharableInventory<?> inventory,
                                        @NotNull String key,
                                        @NotNull Component fallback) {
        @Nullable InventoryButton button = inventory.getButton(key);
        if (button == null || button.getSlots().isEmpty())
            return fallback;
        @Nullable ItemStack itemStack = inventory.getInventory().getItem(Collections.min(button.getSlots()));
        if (itemStack == null || itemStack.isEmpty())
            return fallback;
        return label(itemStack);
    }

    @NotNull
    public static Component label(@NotNull ItemStack itemStack) {
        return itemStack.effectiveName();
    }

    @Nullable
    public static Component tooltip(@NotNull ItemStack itemStack) {
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null)
            return null;
        @Nullable List<Component> lore = itemMeta.lore();
        if (lore == null || lore.isEmpty())
            return null;
        return Component.join(JoinConfiguration.newlines(), lore);
    }
}

package io.github.anjoismysign.bloblib.inventory.dialog;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.inventory.DialogClickEvent;
import io.github.anjoismysign.bloblib.inventory.DialogCloseEvent;
import io.github.anjoismysign.bloblib.inventory.InventoryButton;
import io.github.anjoismysign.bloblib.inventory.InventoryDataRegistry;
import io.github.anjoismysign.bloblib.inventory.InventoryTracker;
import io.github.anjoismysign.bloblib.inventory.MetaInventoryButton;
import io.github.anjoismysign.bloblib.inventory.SharableInventory;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Shows tracked inventories whose 'Dialog' is true as dialogs, and keeps them
 * behaving like their inventories:
 * <ul>
 *     <li>A click checks the button's requirements and runs its handlers through
 *     {@link InventoryDataRegistry#processButtonClick}, with a {@link DialogClickEvent}.</li>
 *     <li>After a click, the dialog is shown again, with whatever the handlers changed,
 *     unless they opened an inventory, showed another BlobLib dialog (such as a
 *     {@link DialogSelector}) or closed the player's inventory.</li>
 *     <li>The close events run once the dialog is left: by opening an inventory or another
 *     BlobLib dialog, by closing a Bedrock form, or by quitting. A Java client closing the dialog
 *     with Escape doesn't tell the server, so its close events wait for one of those.</li>
 * </ul>
 * There is no close button: an inventory that needs one adds it, and its handler, through its
 * {@link InventoryDataRegistry}, as with any other button.
 * <p>
 * Only buttons that cancel the interaction and do something (have actions, a click event
 * registered for them, or a meta) are shown: the rest are decoration, or need a real inventory.
 */
public final class InventoryDialogs implements Listener {
    private final BlobLib plugin;
    private final Map<UUID, Session> sessions;
    /**
     * Keys of the inventories already warned about having no button a menu can show.
     */
    private final Set<String> warnedEmpty;
    /**
     * The player a session's own dialog is being shown to, while it is.
     */
    @Nullable
    private UUID rendering;

    private static final class Session {
        @NotNull
        private final InventoryTracker<?, ?> tracker;
        /**
         * From a click until it is known whether the handlers left the dialog.
         */
        private boolean awaitingClick;
        /**
         * The handlers closed the player's inventory while handling a click.
         */
        private boolean closedByClick;
        private boolean ended;

        private Session(@NotNull InventoryTracker<?, ?> tracker) {
            this.tracker = tracker;
        }
    }

    public InventoryDialogs(@NotNull BlobLib plugin) {
        this.plugin = Objects.requireNonNull(plugin, "'plugin' cannot be null");
        this.sessions = new HashMap<>();
        this.warnedEmpty = new HashSet<>();
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /**
     * Shows the tracker's inventory to the player as a dialog, on the next tick,
     * so that whoever tracked it can still change it before it is shown.
     *
     * @param player  the player
     * @param tracker the tracker of the inventory
     */
    public void show(@NotNull Player player, @NotNull InventoryTracker<?, ?> tracker) {
        Objects.requireNonNull(player, "'player' cannot be null");
        Objects.requireNonNull(tracker, "'tracker' cannot be null");
        Session session = new Session(tracker);
        @Nullable Session previous = sessions.put(player.getUniqueId(), session);
        if (previous != null) {
            end(player, previous);
        }
        Bukkit.getScheduler().runTask(plugin, () -> render(player, session));
    }

    /**
     * Shows again the dialog the player is in, if any, such as after its inventory changed locale.
     *
     * @param player the player
     */
    public void refresh(@NotNull Player player) {
        @Nullable Session session = sessions.get(player.getUniqueId());
        if (session == null || session.awaitingClick) {
            return;
        }
        render(player, session);
    }

    /**
     * @param player the player
     * @return true if the player is in a dialog that shows a tracked inventory
     */
    public boolean isInDialog(@NotNull Player player) {
        return sessions.containsKey(player.getUniqueId());
    }

    /**
     * @param player    the player
     * @param inventory the inventory
     * @return true if the inventory is shown (or about to be shown) to the player as a dialog
     */
    public boolean isShowing(@NotNull Player player, @NotNull SharableInventory<?> inventory) {
        @Nullable Session session = sessions.get(player.getUniqueId());
        return session != null && session.tracker.getInventory() == inventory;
    }

    private boolean isCurrent(@NotNull Player player, @NotNull Session session) {
        return sessions.get(player.getUniqueId()) == session;
    }

    private void render(@NotNull Player player, @NotNull Session session) {
        if (!player.isConnected() || !isCurrent(player, session)) {
            return;
        }
        SharableInventory<?> inventory = session.tracker.getInventory();
        InventoryDataRegistry<?> registry = session.tracker.getRegistry();
        DialogMenu menu = DialogMenu.ofLegacyTitle(inventory.getTitle(), inventory.getDialogColumns());
        inventory.getKeys().stream()
                .filter(key -> firstSlot(inventory.getButton(key)) >= 0)
                .sorted(Comparator.comparingInt(key -> firstSlot(inventory.getButton(key))))
                .forEach(key -> {
                    InventoryButton button = inventory.getButton(key);
                    @Nullable ItemStack itemStack = inventory.getInventory().getItem(firstSlot(button));
                    if (!isShown(key, button, itemStack, registry))
                        return;
                    menu.add(DialogMenu.Entry.ofItem(itemStack, () -> click(player, session, key)));
                });
        menu.onDismiss(() -> {
            if (isCurrent(player, session)) {
                sessions.remove(player.getUniqueId());
            }
            end(player, session);
        });
        if (menu.isEmpty()) {
            // Forms are the default for Bedrock players, so many inventories get here: warn once each.
            if (warnedEmpty.add(inventory.getKey())) {
                plugin.getLogger().warning("'" + inventory.getKey() + "' has no button a dialog or form can show "
                        + "(one that cancels the interaction and has actions, a click event or a meta), "
                        + "so it is opened as an inventory. Set 'Form: false' to always open it as one for Bedrock players.");
            }
            sessions.remove(player.getUniqueId());
            player.openInventory(inventory.getInventory());
            return;
        }
        rendering = player.getUniqueId();
        try {
            menu.show(player);
        } finally {
            rendering = null;
        }
    }

    /**
     * Called whenever BlobLib shows a {@link DialogMenu}: a dialog other than the session's own
     * replaces it on the player's screen, so the player has left the session's inventory,
     * just like opening another inventory does.
     *
     * @param player the player the dialog is shown to
     */
    void onDialogShown(@NotNull Player player) {
        if (player.getUniqueId().equals(rendering))
            return;
        @Nullable Session session = sessions.remove(player.getUniqueId());
        if (session != null)
            end(player, session);
    }

    private static boolean isShown(@NotNull String key,
                                   @NotNull InventoryButton button,
                                   @Nullable ItemStack itemStack,
                                   @NotNull InventoryDataRegistry<?> registry) {
        if (itemStack == null || itemStack.isEmpty())
            return false;
        if (!button.isCancelInteraction())
            return false;
        return !button.getActions().isEmpty()
                || registry.hasClickEvent(key)
                || (button instanceof MetaInventoryButton metaInventoryButton && metaInventoryButton.hasMeta());
    }

    private static int firstSlot(@Nullable InventoryButton button) {
        if (button == null || button.getSlots().isEmpty())
            return -1;
        return Collections.min(button.getSlots());
    }

    private void click(@NotNull Player player, @NotNull Session session, @NotNull String key) {
        if (!player.isConnected() || !isCurrent(player, session))
            return;
        SharableInventory<?> inventory = session.tracker.getInventory();
        InventoryButton button = inventory.getButton(key);
        int slot = firstSlot(button);
        if (slot < 0) {
            render(player, session);
            return;
        }
        session.awaitingClick = true;
        session.closedByClick = false;
        try {
            DialogClickEvent event = DialogClickEvent.of(player, inventory, slot);
            session.tracker.getRegistry().processButtonClick(key, button, player, event);
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE, "Clicking '" + key + "' of dialog '" + inventory.getKey() + "'", throwable);
        }
        // Handlers often open the next menu on the next tick: wait for them before showing this one again.
        Bukkit.getScheduler().runTask(plugin, () -> {
            session.awaitingClick = false;
            if (!isCurrent(player, session)) {
                return;
            }
            if (!player.isConnected() || session.closedByClick) {
                sessions.remove(player.getUniqueId());
                end(player, session);
                return;
            }
            render(player, session);
        });
    }

    /**
     * Runs the close events of the session's inventory, once.
     */
    private void end(@NotNull Player player, @NotNull Session session) {
        if (session.ended)
            return;
        session.ended = true;
        try {
            session.tracker.getRegistry().processCloseEvents(
                    DialogCloseEvent.of(player, session.tracker.getInventory()),
                    session.tracker.getInventory());
        } catch (Throwable throwable) {
            plugin.getLogger().log(Level.SEVERE, "Closing dialog '" + session.tracker.getInventory().getKey() + "'", throwable);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    private void onOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player))
            return;
        @Nullable Session session = sessions.remove(player.getUniqueId());
        if (session != null)
            end(player, session);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player))
            return;
        if (event.getView().getType() != InventoryType.CRAFTING)
            return;
        @Nullable Session session = sessions.get(player.getUniqueId());
        if (session != null && session.awaitingClick)
            session.closedByClick = true;
    }

    @EventHandler
    private void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        @Nullable Session session = sessions.remove(player.getUniqueId());
        if (session != null)
            end(player, session);
    }
}

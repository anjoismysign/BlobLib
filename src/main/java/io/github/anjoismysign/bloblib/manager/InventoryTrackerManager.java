package io.github.anjoismysign.bloblib.manager;

import com.google.common.collect.Maps;
import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.api.BlobLibTranslatableAPI;
import io.github.anjoismysign.bloblib.inventory.BlobInventory;
import io.github.anjoismysign.bloblib.inventory.BlobInventoryTracker;
import io.github.anjoismysign.bloblib.inventory.InventoryButton;
import io.github.anjoismysign.bloblib.inventory.InventoryDataRegistry;
import io.github.anjoismysign.bloblib.inventory.InventoryTracker;
import io.github.anjoismysign.bloblib.inventory.MetaBlobInventory;
import io.github.anjoismysign.bloblib.inventory.MetaBlobInventoryTracker;
import io.github.anjoismysign.bloblib.inventory.MetaInventoryButton;
import io.github.anjoismysign.bloblib.inventory.SharableInventory;
import io.github.anjoismysign.bloblib.inventory.dialog.InventoryDialogs;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerLocaleChangeEvent;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.stream.Stream;

public class InventoryTrackerManager implements Listener {
    private final BlobLib plugin;
    private final Map<Inventory, InventoryTracker<?, ?>> tracker;
    private final Map<UUID, InventoryTracker<?, ?>> playerTracker;
    private final InventoryDialogs dialogs;

    public InventoryTrackerManager() {
        plugin = BlobLib.getInstance();
        Bukkit.getPluginManager().registerEvents(this, plugin);
        this.tracker = new WeakHashMap<>();
        this.playerTracker = Maps.newHashMap();
        this.dialogs = new InventoryDialogs(plugin);
    }

    /**
     * @return what shows tracked inventories whose 'Dialog.Enabled' is true as dialogs
     */
    @NotNull
    public InventoryDialogs getDialogs() {
        return dialogs;
    }

    /**
     * Shows a tracked inventory to the player as a dialog, unless it already is.
     *
     * @param player    the player
     * @param inventory the inventory, whose 'Dialog.Enabled' is true
     * @return false if the inventory isn't tracked, so it can't be shown as a dialog
     */
    public boolean openDialog(@NotNull Player player, @NotNull SharableInventory<?> inventory) {
        @Nullable InventoryTracker<?, ?> inventoryTracker = this.tracker.get(inventory.getInventory());
        if (inventoryTracker == null || inventoryTracker.getInventory() != inventory)
            return false;
        if (!dialogs.isShowing(player, inventory)) {
            dialogs.show(player, inventoryTracker);
        }
        return true;
    }

    /**
     * Opens the tracked inventory to the player: as a dialog (or a Geyser form to a Bedrock player)
     * if it is a menu for the player, else as an inventory.
     */
    private void open(@NotNull Player player, @NotNull InventoryTracker<?, ?> tracker) {
        SharableInventory<?> inventory = tracker.getInventory();
        if (inventory.isMenuFor(player)) {
            dialogs.show(player, tracker);
            return;
        }
        inventory.open(player);
    }

    /**
     * Will track the inventory of the specified player.
     *
     * @param player the player
     * @param key    the key of the inventory
     * @return the BlobInventoryTracker, null if the key is not found
     */
    @Nullable
    public BlobInventoryTracker trackInventory(@NotNull Player player, @NotNull String key) {
        Objects.requireNonNull(player, "player cannot be null");
        Objects.requireNonNull(player, "'" + key + "' is not a valid BlobInventory");
        String locale = player.getLocale();
        locale = BlobLibTranslatableAPI.getInstance().getRealLocale(locale);
        InventoryDataRegistry<InventoryButton> registry = plugin.getInventoryManager().getInventoryDataRegistry(key);
        if (registry == null)
            return null;
        BlobInventory inventory = BlobInventory.ofInventoryBuilderCarrier(registry.get(locale));
        BlobInventoryTracker tracker = BlobInventoryTracker.of(inventory, locale, registry);
        this.tracker.put(inventory.getInventory(), tracker);
        this.playerTracker.put(player.getUniqueId(), tracker);
        open(player, tracker);
        return tracker;
    }

    /**
     * Will track the inventory of the specified player.
     *
     * @param player the player
     * @param key    the key of the inventory
     * @return the MetaBlobInventoryTracker, null if the key is not found
     */
    @Nullable
    public MetaBlobInventoryTracker trackMetaInventory(@NotNull Player player, @NotNull String key) {
        Objects.requireNonNull(player, "player cannot be null");
        String locale = player.getLocale();
        locale = BlobLibTranslatableAPI.getInstance().getRealLocale(locale);
        InventoryDataRegistry<MetaInventoryButton> registry = plugin.getInventoryManager()
                .getMetaInventoryDataRegistry(key);
        if (registry == null)
            return null;
        MetaBlobInventory inventory = MetaBlobInventory.fromInventoryBuilderCarrier(registry.get(locale));
        MetaBlobInventoryTracker tracker = MetaBlobInventoryTracker.of(inventory, locale, registry);
        this.tracker.put(inventory.getInventory(), tracker);
        this.playerTracker.put(player.getUniqueId(), tracker);
        open(player, tracker);
        return tracker;
    }

    @EventHandler
    private void onLocaleChange(PlayerLocaleChangeEvent event) {
        Player player = event.getPlayer();
        InventoryTracker<?, ?> result = this.playerTracker.get(player.getUniqueId());
        if (result == null)
            return;
        this.tracker.remove(result.getInventory().getInventory());
        String locale = event.getLocale();
        result.setLocale(locale);
        this.tracker.put(result.getInventory().getInventory(), result);
        if (result.getInventory().isMenuFor(player))
            dialogs.refresh(player);
    }

    @EventHandler
    public void onPlayerInventoryClick(InventoryClickEvent event) {
        Inventory clickedInventory = event.getClickedInventory();
        if (clickedInventory == null)
            return;
        Inventory topInventory = event.getView().getTopInventory();
        if (clickedInventory.equals(topInventory))
            return;
        InventoryTracker<?, ?> inventoryTracker = this.tracker.get(topInventory);
        if (inventoryTracker == null)
            return;
        SharableInventory<?> sharableInventory = inventoryTracker.getInventory();
        InventoryDataRegistry<?> registry = inventoryTracker.getRegistry();
        registry.processPlayerInventoryClickEvent(event, sharableInventory);
    }

    @EventHandler
    private void onClick(InventoryClickEvent event) {
        Inventory clickedInventory = event.getClickedInventory();
        if (clickedInventory == null)
            return;
        InventoryTracker<?, ?> inventoryTracker = this.tracker.get(clickedInventory);
        if (inventoryTracker == null)
            return;

        SharableInventory<?> sharableInventory = inventoryTracker.getInventory();
        InventoryDataRegistry<?> registry = inventoryTracker.getRegistry();
        int slot = event.getRawSlot();
        Player player = (Player) event.getWhoClicked();

        sharableInventory.getKeys().stream()
                .flatMap(key -> {
                    var button = sharableInventory.getButton(key);
                    if (button == null || !button.containsSlot(slot)) {
                        return Stream.empty();
                    }
                    return Stream.of(Map.entry(key, button));
                })
                .sorted((e1, e2) -> Boolean.compare(
                        e2.getValue().isCancelInteraction(),
                        e1.getValue().isCancelInteraction()
                ))
                .forEach(entry -> registry.processButtonClick(entry.getKey(), entry.getValue(), player, event));
    }

    @EventHandler
    private void onClose(InventoryCloseEvent event) {
        Inventory inventory = event.getInventory();
        InventoryTracker<?, ?> inventoryTracker = this.tracker.get(inventory);
        if (inventoryTracker == null)
            return;
        SharableInventory<?> sharableInventory = inventoryTracker.getInventory();
        InventoryDataRegistry<?> registry = inventoryTracker.getRegistry();
        registry.processCloseEvents(event, sharableInventory);
    }
}

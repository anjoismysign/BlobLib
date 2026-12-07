package io.github.anjoismysign.bloblib.inventory;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * A registry for InventoryBuilderCarrier objects.
 * Holds a default locale and a map of locales to InventoryBuilderCarrier objects.
 * It also holds a ClickEvent object consumed when a button is clicked.
 *
 * @param <T> the type of InventoryButton
 */
public class InventoryDataRegistry<T extends InventoryButton> {
    @NotNull
    private final String defaultLocale, key;
    private final BiFunction<String, String, InventoryBuilderCarrier<T>> lookup;
    private final Map<String, Consumer<BlobInventoryClickEvent>> singleClickEvents;
    private final Map<String, BiConsumer<InventoryCloseEvent, SharableInventory<?>>> closeEvents;
    private final Map<String, BiConsumer<InventoryClickEvent, T>> clickEvents;
    private final Map<String, BiConsumer<BlobInventoryClickEvent, SharableInventory<?>>> playerInventoryClickEvents;

    /**
     * Will instantiate a new InventoryDataRegistry with the specified default locale.
     *
     * @param defaultLocale the default locale
     * @param <T>           the type of InventoryButton
     * @return a new InventoryDataRegistry with the specified default locale
     */
    public static <T extends InventoryButton> InventoryDataRegistry<T> of(
            @NotNull String defaultLocale, @NotNull String key,
            @NotNull BiFunction<String, String, InventoryBuilderCarrier<T>> lookup) {
        Objects.requireNonNull(defaultLocale, "'defaultLocale' cannot be null!");
        Objects.requireNonNull(key, "'key' cannot be null!");
        Objects.requireNonNull(lookup, "'lookup' cannot be null!");
        return new InventoryDataRegistry<>(defaultLocale, key, lookup);
    }

    private InventoryDataRegistry(@NotNull String defaultLocale, @NotNull String key,
                                  @NotNull BiFunction<String, String, InventoryBuilderCarrier<T>> lookup) {
        this.defaultLocale = defaultLocale;
        this.key = key;
        this.lookup = lookup;
        this.singleClickEvents = new HashMap<>();
        this.closeEvents = new HashMap<>();
        this.clickEvents = new HashMap<>();
        this.playerInventoryClickEvents = new HashMap<>();
    }

    /**
     * Will get the carrier for the specified locale, or the default if it doesn't exist.
     *
     * @param locale the locale to get the carrier for
     * @return the carrier for the specified locale, or the default if it doesn't exist
     */
    @NotNull
    public InventoryBuilderCarrier<T> get(String locale) {
        return lookup.apply(key, locale == null ? defaultLocale : locale);
    }

    /**
     * Will get the default carrier.
     *
     * @return the default carrier
     */
    @NotNull
    public InventoryBuilderCarrier<T> getDefault() {
        return lookup.apply(key, defaultLocale);
    }

    @NotNull
    public String getKey() {
        return key;
    }

    /**
     * Will set the click event for the specified button.
     *
     * @param button the button to add the click event for
     * @param event  the click event
     */
    public void onClick(String button, Consumer<BlobInventoryClickEvent> event) {
        this.singleClickEvents.put(button, event);
    }


    /**
     * Will set the click event for all buttons.
     *
     * @param key   the key to add the click event for
     * @param event the click event
     */
    public void onClick(String key, BiConsumer<InventoryClickEvent, T> event) {
        this.clickEvents.put(key, event);
    }

    /**
     * @param button the button to check
     * @return true if a click event was set for the specified button through {@link #onClick(String, Consumer)}
     */
    public boolean hasClickEvent(String button) {
        return this.singleClickEvents.containsKey(button);
    }

    /**
     * Will process a click on a button, the same way whether it came from
     * an inventory or a dialog: checks the button's requirements, then runs
     * the button's own click event, then the click events for all buttons.
     *
     * @param key    the key of the clicked button
     * @param button the clicked button
     * @param player the player who clicked
     * @param event  the click event
     * @return false if the player didn't meet the button's requirements, true otherwise
     */
    public boolean processButtonClick(@NotNull String key,
                                      @NotNull InventoryButton button,
                                      @NotNull Player player,
                                      @NotNull InventoryClickEvent event) {
        if (!button.handleAll(player))
            return false;
        event.setCancelled(button.isCancelInteraction());
        processSingleClickEvent(key, event);
        button.accept(ClickEventProcessor.of(event, this));
        return true;
    }

    /**
     * Will process the click event for the specified button.
     * This is used for specific buttons that have a click event.
     *
     * @param button the button to process the click event for
     * @param event  the click event
     */
    public void processSingleClickEvent(String button, InventoryClickEvent event) {
        Consumer<BlobInventoryClickEvent> clickEvent = this.singleClickEvents.get(button);
        if (clickEvent == null)
            return;
        BlobInventoryClickEvent blobInventoryClickEvent = BlobInventoryClickEvent.of(event);
        clickEvent.accept(blobInventoryClickEvent);
        if (blobInventoryClickEvent.playClickSound() &&
                blobInventoryClickEvent.getWhoClicked() instanceof Player player)
            blobInventoryClickEvent.getClickBlobSound().handle(player);
    }

    /**
     * Will process a click event for the specified button.
     * These are called for all buttons.
     *
     * @param event  the click event to process
     * @param button the button to process the click event for
     */
    public void processClickEvent(InventoryClickEvent event, T button) {
        clickEvents.values().forEach(clickEvent -> {
            if (clickEvent == null)
                return;
            clickEvent.accept(event, button);
        });
    }

    /**
     * Will set the close event for the specified button.
     *
     * @param key   the key to add the close event for
     * @param event the close event
     */
    public void onClose(String key, BiConsumer<InventoryCloseEvent, SharableInventory<?>> event) {
        this.closeEvents.put(key, event);
    }

    /**
     * Will process the close event for the specified button.
     *
     * @param event the close event
     */
    public void processCloseEvents(InventoryCloseEvent event, SharableInventory<?> inventory) {
        closeEvents.values().forEach(closeEvent -> {
            if (closeEvent == null)
                return;
            closeEvent.accept(event, inventory);
        });
    }

    /**
     * Will set the click event whenever clicking on the player's inventory.
     *
     * @param key   the key to add the click event for
     * @param event the click event
     */
    public void onPlayerInventoryClick(String key, BiConsumer<BlobInventoryClickEvent, SharableInventory<?>> event) {
        this.playerInventoryClickEvents.put(key, event);
    }

    /**
     * Will process the click event whenever clicking on the player's inventory.
     *
     * @param event     the click event
     * @param inventory the inventory
     */
    public void processPlayerInventoryClickEvent(InventoryClickEvent event, SharableInventory<?> inventory) {
        BlobInventoryClickEvent blobInventoryClickEvent = BlobInventoryClickEvent.of(event);
        blobInventoryClickEvent.setPlayClickSound(false);
        playerInventoryClickEvents.values().forEach(playerInventoryClickEvent -> {
            if (playerInventoryClickEvent == null)
                return;
            playerInventoryClickEvent.accept(blobInventoryClickEvent, inventory);
        });
        if (blobInventoryClickEvent.playClickSound() &&
                blobInventoryClickEvent.getWhoClicked() instanceof Player player)
            blobInventoryClickEvent.getClickBlobSound().handle(player);
    }
}

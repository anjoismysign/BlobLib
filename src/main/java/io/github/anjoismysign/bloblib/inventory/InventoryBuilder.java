package io.github.anjoismysign.bloblib.inventory;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.inventory.dialog.BedrockForms;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackModder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;

public abstract class InventoryBuilder<T extends InventoryButton> {
    private static final Logger LOGGER = BlobLib.getInstance().getLogger();

    private String title;
    private int size;
    private ButtonManager<T> buttonManager;
    @Nullable
    protected String key;
    @Nullable
    protected String path;
    @Nullable
    protected String locale;
    protected final Map<String, ItemStack> defaultButtons = new HashMap<>();
    private boolean dialog = InventoryBuilderCarrier.DEFAULT_DIALOG;
    private int dialogColumns = InventoryBuilderCarrier.DEFAULT_DIALOG_COLUMNS;
    @NotNull
    private InventoryForm form = InventoryForm.DEFAULT;

    /**
     * @return true if this inventory is shown to players as a dialog instead of an inventory
     */
    public boolean isDialog() {
        return dialog;
    }

    /**
     * @return the columns a dialog lays its buttons out in
     */
    public int getDialogColumns() {
        return dialogColumns;
    }

    /**
     * Sets whether this inventory is shown to players as a dialog instead of an inventory.
     *
     * @param dialog        true to show it as a dialog
     * @param dialogColumns the columns a dialog lays its buttons out in, at least 1
     */
    public void setDialog(boolean dialog, int dialogColumns) {
        this.dialog = dialog;
        this.dialogColumns = Math.max(1, dialogColumns);
    }

    /**
     * @return true if this inventory is shown to Bedrock players (through Geyser) as a form instead of an inventory,
     * which it is unless 'Form.Enabled: false'
     */
    public boolean isForm() {
        return form.enabled();
    }

    /**
     * Sets whether this inventory is shown to Bedrock players (through Geyser) as a form instead of an inventory,
     * keeping the form's title and content.
     *
     * @param form true to show it as a form
     */
    public void setForm(boolean form) {
        this.form = this.form.withEnabled(form);
    }

    /**
     * @return how this inventory is shown to Bedrock players as a form: whether it is, its title and its content
     */
    @NotNull
    public InventoryForm getForm() {
        return form;
    }

    /**
     * Sets how this inventory is shown to Bedrock players as a form.
     *
     * @param form whether it is, its title and its content
     */
    public void setForm(@NotNull InventoryForm form) {
        this.form = Objects.requireNonNull(form, "'form' cannot be null");
    }

    /**
     * @param player the player
     * @return true if this inventory is shown to the player as a menu (a Geyser form to
     * a Bedrock player, a dialog to anyone else) instead of an inventory
     */
    public boolean isMenuFor(@NotNull Player player) {
        return BedrockForms.isBedrockPlayer(player) ? form.enabled() : dialog;
    }

    /**
     * Copies how this inventory is shown (as a dialog or not) to another one.
     *
     * @param other the inventory to copy to
     * @param <B>   the type of the other inventory
     * @return the other inventory
     */
    @NotNull
    protected <B extends InventoryBuilder<?>> B copyDialogTo(@NotNull B other) {
        other.setDialog(dialog, dialogColumns);
        other.setForm(form);
        return other;
    }

    public void setPath(@Nullable String path) {
        this.path = path;
    }

    public @Nullable String getPath() {
        return path;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public ButtonManager<T> getButtonManager() {
        return buttonManager;
    }

    public void setButtonManager(ButtonManager<T> buttonManager) {
        this.buttonManager = buttonManager;
    }

    @Nullable
    public Set<Integer> getSlots(String key) {
        return buttonManager.get(key);
    }

    public ItemStack getButton(int slot) {
        return buttonManager.get(slot);
    }

    @Nullable
    public T getButton(String key) {
        var button = buttonManager.getButton(key);
        var isNull = button == null;
        if (isNull){
            BlobLib.getInstance().getLogger().severe("Cannot find button "+debugButton(key));
        }
        return button;
    }

    public Collection<String> getKeys() {
        return buttonManager.keys();
    }

    /**
     * Adds a default button using the specified key.
     * Default buttons are meant to persist inventory
     * changes.
     *
     * @param key The key of the button
     */
    public void addDefaultButton(String key) {
        for (Integer i : getSlots(key)) {
            addDefaultButton(key, getButton(i));
            break;
        }
    }

    /**
     * Loads/reloads the default buttons.
     */
    public void loadDefaultButtons() {
        defaultButtons.clear();
        getKeys().forEach(this::addDefaultButton);
    }

    /**
     * Adds a default button to the memory of the inventory.
     *
     * @param name The name of the button
     * @param item The ItemStack of the button
     */
    public void addDefaultButton(String name, ItemStack item) {
        defaultButtons.put(name, item);
    }

    /**
     * Searches for the ItemStack that is linked to said key.
     *
     * @param key The key of the button
     * @return The ItemStack
     */
    @Nullable
    public ItemStack getDefaultButton(String key) {
        return defaultButtons.get(key);
    }

    /**
     * Searches for the ItemStack that is linked to said key.
     * The ItemStack is cloned and then returned.
     *
     * @param key The key of the button
     * @return The cloned ItemStack
     */
    @Nullable
    public ItemStack cloneDefaultButton(String key) {
        return defaultButtons.get(key).clone();
    }

    /**
     * Retrieves the default buttons
     *
     * @return The default buttons
     */
    @NotNull
    public Map<String, ItemStack> getDefaultButtons() {
        return defaultButtons;
    }

    public boolean isInsideButton(String key, int slot) {
        T button = getButton(key);
        if (button == null) {
            LOGGER.severe("InventoryButton with key '" + key + "' inside " +
                    "inventory '" + getTitle() + "' does not exist!");
            return false;
        }
        return button.containsSlot(slot);
    }

    /**
     * Will handle both the permission and payment of the button.
     * Should always be checked!
     *
     * @param key    The key of the button.
     * @param player The player to handle the permission and payment for.
     * @return Whether the permission and payment was handled successfully.
     */
    public boolean handleAll(String key, Player player) {
        T button = getButton(key);
        if (button == null) {
            LOGGER.severe("InventoryButton with key '" + key + "' inside " +
                    "inventory '" + getTitle() + "' does not exist!");
            return false;
        }
        return button.handleAll(player);
    }

    /**
     * Builds the inventory since by default its reference is null
     */
    public void buildInventory() {
        @Nullable Inventory inventory = getInventory();
        Objects.requireNonNull(inventory, "Inventory cannot be null!");
        getButtonManager().getIntegerKeys().forEach((slot, supplier)->{
            setButton(slot, supplier.get());
        });
    }

    /**
     * Retrieves the inventory
     *
     * @return The inventory if is not null, otherwise null.
     */
    @Nullable
    abstract Inventory getInventory();

    /**
     * Sets the button at the specified slot
     *
     * @param slot      The slot to set the button at
     * @param itemStack The ItemStack to set the button to
     */
    public void setButton(int slot, ItemStack itemStack) {
        @Nullable Inventory inventory = getInventory();
        if (inventory == null){
            return;
        }
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(BlobLib.getInstance(), () -> {
                setButton(slot, itemStack);
            });
            return;
        }
        try {
            getInventory().setItem(slot, itemStack);
        } catch (ArrayIndexOutOfBoundsException ignored) {
        }
    }

    /**
     * Refills all ItemStacks that belong to a said key
     *
     * @param key The key of the button
     */
    public void refillButton(String key) {
        @Nullable Set<Integer> slots = getSlots(key);
        if (slots == null){
            return;
        }
        for (Integer index : slots) {
            setButton(index, getButton(index));
        }
    }

    /**
     * Opens the inventory to the player.
     * <p>
     * If it is a menu for the player (see {@link #isMenuFor(Player)}) and it is tracked
     * (see {@link io.github.anjoismysign.bloblib.api.BlobLibInventoryAPI#trackInventory}),
     * it is shown as a dialog, or as a Geyser form to a Bedrock player, instead, unless it already is.
     * An untracked inventory has no handlers for a menu to run, so it is always opened as an inventory.
     *
     * @param player the player
     */
    public void open(Player player) {
        if (isMenuFor(player) && this instanceof SharableInventory<?> sharableInventory
                && BlobLib.getInstance().getInventoryTrackerManager().openDialog(player, sharableInventory)) {
            return;
        }
        @Nullable Inventory inventory = getInventory();
        Objects.requireNonNull(inventory, "Inventory is null!");
        player.openInventory(inventory);
    }

    /**
     * Will modify the ItemStacks of the button.
     * Allows replacing the entire ItemStack.
     *
     * @param key      The key of the button.
     * @param function The consumer to modify the ItemStacks.
     */
    public void modify(String key, Function<ItemStack, ItemStack> function) {
        T button = getButton(key);
        if (button != null)
            button.getSlots().forEach(slot -> {
                ItemStack item = getButton(slot);
                if (item != null) {
                    ItemStack result = function.apply(item);
                    setButton(slot, result);
                }
            });
    }

    /**
     * Will modify the ItemStacks of the button with an ItemStackModder.
     * Doesn't allow replacing the entire ItemStack.
     *
     * @param key      The key of the button.
     * @param consumer The consumer to modify the ItemStacks.
     */
    public void modder(String key, Consumer<ItemStackModder> consumer) {
        modify(key, item -> {
            consumer.accept(ItemStackModder.mod(item));
            return item;
        });
    }

    @Nullable
    public String getLocale() {
        return locale;
    }

    @Nullable
    public String getKey() {
        return key;
    }

    @NotNull
    public String debugButton(String key){
        return path == null ? this.key+":"+key : path+":"+key;
    }
}

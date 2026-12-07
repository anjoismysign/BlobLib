package io.github.anjoismysign.bloblib.translatable;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.api.BlobLibTranslatableAPI;
import io.github.anjoismysign.bloblib.domain.TranslatableRarity;
import io.github.anjoismysign.bloblib.event.TranslatableItemCloneEvent;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemForm;
import io.github.anjoismysign.bloblib.resourcepack.PackIndex;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public interface TranslatableItem extends Translatable<ItemStack> {

    static final String KEY_PREFIX = "translatableitem_key:";
    static final String LOCALE_PREFIX = "translatableitem_locale:";

    /**
     * Orders the CustomModelData strings of a TranslatableItem.
     * <p>
     * The key always goes first, since the generated resource pack selects the model
     * of a TranslatableItem by the CustomModelData string at index 0. The locale goes
     * last, and any other string is kept in between, in its order.
     *
     * @param strings The current CustomModelData strings.
     * @param key     The key of the TranslatableItem, or null to keep the current one.
     * @param locale  The locale of the TranslatableItem.
     * @return The ordered strings.
     */
    @NotNull
    static List<String> customModelDataStrings(@NotNull List<String> strings,
                                               @Nullable String key,
                                               @NotNull String locale) {
        if (key == null)
            key = strings.stream()
                    .filter(line -> line.startsWith(KEY_PREFIX))
                    .map(line -> line.substring(KEY_PREFIX.length()))
                    .findFirst()
                    .orElse(null);
        List<String> list = new ArrayList<>();
        if (key != null)
            list.add(KEY_PREFIX + key);
        strings.stream()
                .filter(line -> !line.startsWith(KEY_PREFIX))
                .filter(line -> !line.startsWith(LOCALE_PREFIX))
                .forEach(list::add);
        list.add(LOCALE_PREFIX + locale);
        return list;
    }

    /**
     * Gets a TranslatableItem by an ItemStack
     *
     * @param itemStack The ItemStack to get the TranslatableItem by.
     * @return The TranslatableItem, or null if it doesn't exist.
     */
    @Nullable
    static TranslatableItem byItemStack(@Nullable ItemStack itemStack) {
        if (itemStack == null)
            return null;
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null)
            return null;
        CustomModelDataComponent dataComponent = itemMeta.getCustomModelDataComponent();
        String key = null;
        String locale = null;
        for (String data : dataComponent.getStrings()) {
            if (data.startsWith(KEY_PREFIX))
                key = data.replace(KEY_PREFIX, "");
            if (data.startsWith(LOCALE_PREFIX))
                locale = data.replace(LOCALE_PREFIX, "");
        }
        if (key == null || locale == null)
            return null;
        @Nullable TranslatableItem translatableItem = TranslatableItem.by(key);
        if (translatableItem == null)
            return null;
        return translatableItem.localize(locale);
    }

    /**
     * Gets a TranslatableItem by its identifier. Key is the same as identifier.
     *
     * @param identifier The identifier to get the tag set by.
     * @return The TranslatableItem, or null if it doesn't exist.
     */
    @Nullable
    static TranslatableItem by(@NotNull String identifier) {
        Objects.requireNonNull(identifier);
        return BlobLibTranslatableAPI.getInstance().getTranslatableItem(identifier);
    }

    /**
     * Creates a locale overlay of a TranslatableItem.
     * <p>
     * The overlay carries translatable text alone. Every other field is inherited
     * from the default locale (en_us) asset of the same reference, which is
     * resolved lazily so that load order does not matter.
     * <p>
     * The inherited text is not: display name, item name and lore start unset, as
     * if the ItemMeta had never been touched, and only what this overlay declares
     * is applied.
     *
     * @param reference   The identifier of the asset.
     * @param locale      The locale this overlay belongs to.
     * @param displayName The display name, or null to leave it unset.
     * @param itemName    The item name, or null to leave it unset.
     * @param lore        The lore, or null to leave it unset.
     * @param miniMessage Whether the overlay parses as MiniMessage, or null to inherit.
     * @return The overlaying TranslatableItem.
     */
    @NotNull
    static TranslatableItem forLocale(@NotNull String reference,
                                      @NotNull String locale,
                                      @Nullable String displayName,
                                      @Nullable String itemName,
                                      @Nullable List<String> lore,
                                      @Nullable Boolean miniMessage) {
        return forLocale(reference, locale, displayName, itemName, lore, miniMessage, ItemForm.NONE);
    }

    /**
     * Creates a locale overlay of a TranslatableItem, with the text it shows on Bedrock forms.
     *
     * @param reference   The identifier of the asset.
     * @param locale      The locale this overlay belongs to.
     * @param displayName The display name, or null to leave it unset.
     * @param itemName    The item name, or null to leave it unset.
     * @param lore        The lore, or null to leave it unset.
     * @param miniMessage Whether the overlay parses as MiniMessage, or null to inherit.
     * @param form        The Bedrock form text, {@link ItemForm#NONE} to leave it unset.
     * @return The overlaying TranslatableItem.
     * @see #forLocale(String, String, String, String, List, Boolean)
     */
    @NotNull
    static TranslatableItem forLocale(@NotNull String reference,
                                      @NotNull String locale,
                                      @Nullable String displayName,
                                      @Nullable String itemName,
                                      @Nullable List<String> lore,
                                      @Nullable Boolean miniMessage,
                                      @NotNull ItemForm form) {
        Objects.requireNonNull(reference, "'reference' cannot be null");
        Objects.requireNonNull(form, "'form' cannot be null");
        Objects.requireNonNull(locale, "'locale' cannot be null");
        return new TranslatableItem() {
            @NotNull
            private BlobTranslatableItem overlay() {
                TranslatableItem asset = BlobLib.getInstance().getTranslatableItemManager().getAsset(reference);
                if (!(asset instanceof BlobTranslatableItem base))
                    throw new NullPointerException("No default locale (en_us) provided for '" + reference + "' TranslatableItem");
                return base.overlay(locale, displayName, itemName, lore, miniMessage, form);
            }

            @Override
            public @NotNull ItemStack get() {
                return overlay().get();
            }

            @Override
            public TranslatableRarity getRarity() {
                return overlay().getRarity();
            }

            @Override
            public boolean hideFromView() {
                return overlay().hideFromView();
            }

            @Override
            public @NotNull TranslatableItem modify(Function<String, String> function) {
                return overlay().modify(function);
            }

            @Override
            public @NotNull String identifier() {
                return reference;
            }

            @Override
            public @NotNull String locale() {
                return locale;
            }
        };
    }

    /**
     * Will attempt to localize a specific ItemStack while preserving
     * their NBTs.
     *
     * @param itemStack The ItemStack to process. If null, nothing happens.
     * @param locale    The target locale.
     */
    static void localize(@Nullable ItemStack itemStack,
                         @NotNull String locale) {
        TranslatableItem translatableItem = TranslatableItem.byItemStack(itemStack);
        if (translatableItem == null) {
            return;
        }
        TranslatableItem localized = translatableItem.localize(locale);
        ItemStack toStack = localized.getClone();
        ItemMeta from = itemStack.getItemMeta();
        Objects.requireNonNull(from);
        ItemMeta to = toStack.getItemMeta();
        Objects.requireNonNull(to);
        if (to.hasItemName()){
            from.setItemName(to.getItemName());
        } else {
            from.setItemName(null);
        }
        if (to.hasDisplayName()) {
            from.setDisplayName(to.getDisplayName());
        } else {
            from.setDisplayName(null);
        }
        if (to.hasLore()) {
            from.setLore(to.getLore());
        } else {
            from.setLore(null);
        }
        ItemForm.of(to).applyTo(from);
        var component = from.getCustomModelDataComponent();
        component.setStrings(customModelDataStrings(component.getStrings(), null, locale));
        from.setCustomModelDataComponent(component);
        itemStack.setItemMeta(from);
        PackIndex.INSTANCE.applyEquipment(translatableItem.identifier(), itemStack);
    }

    /**
     * Localizes the TranslatableItem to a specific locale.
     *
     * @param locale The locale to localize to.
     * @return The localized TranslatableItem.
     */
    @Nullable
    default TranslatableItem localize(@NotNull String locale) {
        Objects.requireNonNull(locale, "'locale' cannot be null");
        if (locale().equals(locale))
            return this;
        return BlobLibTranslatableAPI.getInstance()
                .getTranslatableItem(identifier(),
                        locale);
    }

    /**
     * Localizes the TranslatableItem to a specific player's locale.
     *
     * @param player The player to localize to.
     * @return The localized TranslatableItem.
     */
    default TranslatableItem localize(@NotNull Player player) {
        Objects.requireNonNull(player, "'player' cannot be null");
        return localize(player.getLocale());
    }

    /**
     * Will get the TranslatableItemModder for this TranslatableItem.
     *
     * @return The TranslatableItemModder.
     */
    default TranslatableItemModder modder() {
        return TranslatableItemModder.mod(this);
    }

    TranslatableRarity getRarity();

    /**
     * Will get a clone of the TranslatableItem, allowing
     * other plugins to modify the ItemStack.
     *
     * @param callEvent If the event should be called.
     * @return The clone.
     */
    default ItemStack getClone(boolean callEvent) {
        ItemStack clone = new ItemStack(get());
        if (!callEvent)
            return clone;
        TranslatableItemCloneEvent event = new TranslatableItemCloneEvent(this, clone);
        Bukkit.getPluginManager().callEvent(event);
        return event.getClone();
    }

    /**
     * Will get a clone of the TranslatableItem, allowing
     * other plugins to modify the ItemStack.
     * Event will be called.
     *
     * @return The clone.
     */
    default ItemStack getClone() {
        return getClone(true);
    }

    /**
     * Applies the TranslatableItem to an existing ItemStack without overwriting its data.
     * This doesn't translate an already valid TranslatableItem instance!
     * It only applies the display name, lore and Bedrock form text (see {@link ItemForm}).
     * It also sets the locale and reference in the ItemStack's NBT, making it a valid TranslatableItem instance.
     * This method is useful in cases of which another plugin manages ItemStacks.
     *
     * @param itemStack The ItemStack to apply the TranslatableItem to.
     * @param locale    The locale to apply.
     */
    default void apply(@NotNull ItemStack itemStack, @NotNull String locale) {
        Objects.requireNonNull(itemStack, "'hand' cannot be null");
        Objects.requireNonNull(locale, "'locale' cannot be null");
        TranslatableItem localized = localize(locale);
        locale = localized.locale();
        String key = localized.identifier();
        ItemStack translatedItem = localized.getClone();
        ItemMeta translatedMeta = translatedItem.getItemMeta();
        String name = translatedMeta.hasDisplayName() ? translatedMeta.getDisplayName() : null;
        List<String> lore = translatedMeta.hasLore() ? translatedMeta.getLore() : null;
        ItemMeta handMeta = itemStack.getItemMeta();
        if (name != null)
            handMeta.setDisplayName(name);
        if (lore != null)
            handMeta.setLore(lore);
        ItemForm form = ItemForm.of(translatedMeta);
        if (!form.isEmpty())
            form.applyTo(handMeta);
        var component = handMeta.getCustomModelDataComponent();
        component.setStrings(customModelDataStrings(component.getStrings(), key, locale));
        handMeta.setCustomModelDataComponent(component);
        itemStack.setItemMeta(handMeta);
        PackIndex.INSTANCE.applyEquipment(key, itemStack);
    }

    /**
     * Applies the TranslatableItem to an existing ItemStack without overwriting its data.
     * This doesn't translate an already valid TranslatableItem instance!
     * It only applies the display name and lore.
     * It also sets the locale and reference in the ItemStack's NBT, making it a valid TranslatableItem instance.
     * This method is useful in cases of which another plugin manages ItemStacks.
     *
     * @param itemStack The ItemStack to apply the TranslatableItem to.
     * @param player    The player to apply the TranslatableItem to.
     */
    default void apply(@NotNull ItemStack itemStack, @NotNull Player player) {
        Objects.requireNonNull(player, "'player' cannot be null");
        apply(itemStack, player.getLocale());
    }

    /**
     * @return Whether to hide this TranslatableItem in a view (like in "/bloblib translatableitem view")
     */
    boolean hideFromView();
}

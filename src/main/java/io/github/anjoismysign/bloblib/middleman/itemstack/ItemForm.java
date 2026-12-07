package io.github.anjoismysign.bloblib.middleman.itemstack;

import io.github.anjoismysign.bloblib.utility.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Function;

/**
 * How an item reads as a button of a Bedrock (Geyser) form, read from the 'Form' section of an 'ItemStack':
 * <pre>
 * ItemStack:
 *   Material: DIAMOND
 *   DisplayName: "&amp;bShiny Diamond"
 *   Form:
 *     Label: "&amp;bDiamond"          # instead of the item's name
 *     Tooltip: "&amp;7%price% coins"  # instead of the lore's first line, "" for none
 *     Image: "textures/items/diamond.png"  # a resource pack path, or an http(s) URL
 * </pre>
 * Every field is optional. It is kept in the item's PersistentDataContainer, so it travels with the item:
 * placeholders replaced in its name and lore (see {@link ItemStackModder#modify(Function)}) are replaced
 * in it too, and localizing a TranslatableItem swaps it along with its name and lore.
 * <p>
 * The text is stored with legacy color codes (§), which is what Bedrock forms read.
 *
 * @param label   the button's label, or null to use the item's name
 * @param tooltip the line under the label, or null to use the lore's first line; empty for none
 * @param image   the button's image, or null for none
 */
public record ItemForm(@Nullable String label,
                       @Nullable String tooltip,
                       @Nullable String image) {

    public static final String SECTION = "Form";

    private static final NamespacedKey LABEL = new NamespacedKey("bloblib", "form_label");
    private static final NamespacedKey TOOLTIP = new NamespacedKey("bloblib", "form_tooltip");
    private static final NamespacedKey IMAGE = new NamespacedKey("bloblib", "form_image");

    /**
     * An item that sets nothing, and so reads as its name and lore.
     */
    public static final ItemForm NONE = new ItemForm(null, null, null);

    public boolean isEmpty() {
        return label == null && tooltip == null && image == null;
    }

    /**
     * Reads the 'Form' section of an 'ItemStack' section, as written: see {@link #parse(boolean)}.
     *
     * @param itemStackSection the 'ItemStack' section
     * @return the form, {@link #NONE} if the section has no 'Form'
     */
    @NotNull
    public static ItemForm read(@NotNull ConfigurationSection itemStackSection) {
        Objects.requireNonNull(itemStackSection, "'itemStackSection' cannot be null");
        @Nullable ConfigurationSection section = itemStackSection.getConfigurationSection(SECTION);
        if (section == null) {
            return NONE;
        }
        return new ItemForm(section.getString("Label", null),
                section.getString("Tooltip", null),
                section.getString("Image", null));
    }

    /**
     * Parses the text as written into legacy color codes (§), the way the item's name and lore are parsed.
     *
     * @param isMiniMessage whether the text is MiniMessage, else it uses legacy color codes (&amp;)
     * @return the parsed form
     */
    @NotNull
    public ItemForm parse(boolean isMiniMessage) {
        return new ItemForm(text(label, isMiniMessage), text(tooltip, isMiniMessage), image);
    }

    @Nullable
    private static String text(@Nullable String text, boolean isMiniMessage) {
        if (text == null) {
            return null;
        }
        if (isMiniMessage) {
            return LegacyComponentSerializer.legacySection().serialize(MiniMessage.miniMessage().deserialize(text));
        }
        return TextColor.PARSE(text);
    }

    /**
     * @param itemStack the item
     * @return how the item reads as a form button, {@link #NONE} if it sets nothing
     */
    @NotNull
    public static ItemForm of(@Nullable ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return NONE;
        }
        return of(itemStack.getItemMeta());
    }

    @NotNull
    public static ItemForm of(@NotNull ItemMeta itemMeta) {
        PersistentDataContainer container = itemMeta.getPersistentDataContainer();
        return new ItemForm(container.get(LABEL, PersistentDataType.STRING),
                container.get(TOOLTIP, PersistentDataType.STRING),
                container.get(IMAGE, PersistentDataType.STRING));
    }

    /**
     * Writes this form to the item meta, replacing whatever form it had (a field that is null here is removed).
     *
     * @param itemMeta the item meta
     */
    public void applyTo(@NotNull ItemMeta itemMeta) {
        PersistentDataContainer container = itemMeta.getPersistentDataContainer();
        set(container, LABEL, label);
        set(container, TOOLTIP, tooltip);
        set(container, IMAGE, image);
    }

    /**
     * Writes this form to the item, replacing whatever form it had.
     *
     * @param itemStack the item
     */
    public void applyTo(@NotNull ItemStack itemStack) {
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return;
        }
        applyTo(itemMeta);
        itemStack.setItemMeta(itemMeta);
    }

    /**
     * @param function what the label and the tooltip go through, such as a placeholder replacement
     * @return this form with its label and tooltip modified
     */
    @NotNull
    public ItemForm modify(@NotNull Function<String, String> function) {
        return new ItemForm(label == null ? null : function.apply(label),
                tooltip == null ? null : function.apply(tooltip),
                image);
    }

    /**
     * Runs the label and the tooltip of the item's form, if any, through a function.
     *
     * @param itemMeta the item meta
     * @param function what they go through, such as a placeholder replacement
     */
    public static void modify(@NotNull ItemMeta itemMeta, @NotNull Function<String, String> function) {
        ItemForm form = of(itemMeta);
        if (form.label == null && form.tooltip == null) {
            return;
        }
        form.modify(function).applyTo(itemMeta);
    }

    private static void set(@NotNull PersistentDataContainer container,
                            @NotNull NamespacedKey key,
                            @Nullable String value) {
        if (value == null) {
            container.remove(key);
        } else {
            container.set(key, PersistentDataType.STRING, value);
        }
    }
}

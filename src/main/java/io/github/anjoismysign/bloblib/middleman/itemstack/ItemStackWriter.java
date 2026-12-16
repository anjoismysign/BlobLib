package io.github.anjoismysign.bloblib.middleman.itemstack;

import com.destroystokyo.paper.profile.ProfileProperty;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.anjoismysign.bloblib.middleman.itemsadder.ItemsAdderMiddleman;
import io.github.anjoismysign.bloblib.middleman.itemstack.component.ComponentParser;
import io.github.anjoismysign.bloblib.middleman.itemstack.component.ComponentParserRegistry;
import io.github.anjoismysign.bloblib.middleman.itemstack.component.WriterSupport;
import io.github.anjoismysign.bloblib.middleman.librearmors.LibreArmorsMiddleman;
import io.github.anjoismysign.bloblib.weaponmechanics.WeaponMechanicsMiddleman;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;

/**
 * Writes an ItemStack as an {@code ItemStack} configuration section, the inverse of
 * {@link ItemStackReader#OMNI_STACK}: reading the written section builds the same item.
 * <ul>
 *     <li>A WeaponMechanics weapon is written as {@code Material: WM-<title>}, an
 *     ItemsAdder item as {@code Material: IA-<namespaced id>} and a LibreArmors piece as
 *     {@code Material: LA-<piece id>}. Only {@code Amount} is written next to them,
 *     since their provider builds everything else.</li>
 *     <li>A player head whose profile is nothing but a skin URL is written as
 *     {@code Material: HEAD-<url>}. Its other components are written as usual.</li>
 *     <li>Text (display name, item name, lore, book pages, sign lines, attribute
 *     displays) follows the {@link TextFormat}: MiniMessage with
 *     {@code minimessage: true} by default, or legacy {@code &} codes.</li>
 *     <li>Every data component is written by the {@link ComponentParser#write} of the
 *     parsers in {@link ComponentParserRegistry}. A component that keeps the default
 *     of its item type is not written.</li>
 * </ul>
 * Data the reader has no format for (such as custom data or persistent data
 * containers) is not written.
 */
@SuppressWarnings("UnstableApiUsage")
public final class ItemStackWriter {

    private ItemStackWriter() {
    }

    /**
     * Writes an ItemStack into a new section, with text as MiniMessage.
     *
     * @param itemStack The ItemStack to write
     * @return The written {@code ItemStack} section
     */
    @NotNull
    public static ConfigurationSection write(@NotNull ItemStack itemStack) {
        return write(itemStack, TextFormat.MINI_MESSAGE);
    }

    /**
     * Writes an ItemStack into a new section.
     *
     * @param itemStack The ItemStack to write
     * @param format    How text is written
     * @return The written {@code ItemStack} section
     */
    @NotNull
    public static ConfigurationSection write(@NotNull ItemStack itemStack,
                                             @NotNull TextFormat format) {
        MemoryConfiguration section = new MemoryConfiguration();
        write(itemStack, section, format);
        return section;
    }

    /**
     * Writes an ItemStack into a section, with text as MiniMessage.
     *
     * @param itemStack The ItemStack to write
     * @param section   The {@code ItemStack} section to write into
     */
    public static void write(@NotNull ItemStack itemStack,
                             @NotNull ConfigurationSection section) {
        write(itemStack, section, TextFormat.MINI_MESSAGE);
    }

    /**
     * Writes an ItemStack into a section.
     *
     * @param itemStack The ItemStack to write
     * @param section   The {@code ItemStack} section to write into
     * @param format    How text is written: {@link TextFormat#MINI_MESSAGE} (lossless,
     *                  marks {@code minimessage: true}) or {@link TextFormat#LEGACY}
     *                  ({@code &} codes, read through {@link io.github.anjoismysign.bloblib.utility.TextColor#PARSE})
     */
    public static void write(@NotNull ItemStack itemStack,
                             @NotNull ConfigurationSection section,
                             @NotNull TextFormat format) {
        Objects.requireNonNull(itemStack, "'itemStack' cannot be null");
        Objects.requireNonNull(section, "'section' cannot be null");
        Objects.requireNonNull(format, "'format' cannot be null");
        if (itemStack.isEmpty())
            throw new IllegalArgumentException("'itemStack' is empty");

        @Nullable String weaponTitle = WeaponMechanicsMiddleman.getInstance().getWeaponTitle(itemStack);
        if (weaponTitle != null) {
            writeProvided(itemStack, section, "WM-" + weaponTitle);
            return;
        }
        @Nullable String customStackId = ItemsAdderMiddleman.getInstance().customStackId(itemStack);
        if (customStackId != null) {
            writeProvided(itemStack, section, "IA-" + customStackId);
            return;
        }
        @Nullable String pieceId = LibreArmorsMiddleman.getInstance().pieceId(itemStack);
        if (pieceId != null) {
            writeProvided(itemStack, section, "LA-" + pieceId);
            return;
        }

        @Nullable String headUrl = headUrl(itemStack);
        section.set("Material", headUrl != null ? "HEAD-" + headUrl : itemStack.getType().name());

        @Nullable Component displayName = WriterSupport.data(itemStack, DataComponentTypes.CUSTOM_NAME);
        if (displayName != null)
            section.set("DisplayName", WriterSupport.text(section, format, displayName));
        @Nullable Component itemName = WriterSupport.data(itemStack, DataComponentTypes.ITEM_NAME);
        if (itemName != null)
            section.set("ItemName", WriterSupport.text(section, format, itemName));
        @Nullable ItemLore lore = WriterSupport.data(itemStack, DataComponentTypes.LORE);
        if (lore != null && !lore.lines().isEmpty())
            section.set("Lore", lore.lines().stream().map(line -> WriterSupport.text(section, format, line)).toList());

        for (ComponentParser parser : ComponentParserRegistry.parsers()) {
            parser.write(itemStack, section, format);
        }
        // HEAD- already carries the profile
        if (headUrl != null)
            section.set("Profile", null);
    }

    /**
     * Writes an item built by another plugin: its Material reference and Amount alone.
     */
    private static void writeProvided(@NotNull ItemStack itemStack,
                                      @NotNull ConfigurationSection section,
                                      @NotNull String material) {
        section.set("Material", material);
        if (itemStack.getAmount() != 1)
            section.set("Amount", itemStack.getAmount());
    }

    /**
     * Gets the skin URL of a player head whose profile carries a skin URL and
     * nothing else (no name, id, signature, cape or slim model), so that
     * {@code HEAD-<url>} through {@link ItemStackReader#resolvableProfile(String)}
     * reads back a head with the same skin. Mojang metadata such as the timestamp
     * is dropped. Any other head is written with a {@code Profile} section instead.
     *
     * @return The skin URL, or null if the item is not such a head
     */
    @Nullable
    private static String headUrl(@NotNull ItemStack itemStack) {
        if (itemStack.getType() != Material.PLAYER_HEAD)
            return null;
        @Nullable ResolvableProfile profile = WriterSupport.data(itemStack, DataComponentTypes.PROFILE);
        if (profile == null || profile.name() != null || profile.uuid() != null
                || !profile.skinPatch().isEmpty() || profile.properties().size() != 1)
            return null;
        ProfileProperty property = profile.properties().iterator().next();
        if (!property.getName().equals("textures") || property.getSignature() != null)
            return null;
        try {
            String json = new String(Base64.getDecoder().decode(property.getValue()), StandardCharsets.UTF_8);
            JsonObject textures = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("textures");
            if (textures == null || textures.size() != 1)
                return null;
            JsonObject skin = textures.getAsJsonObject("SKIN");
            if (skin == null || skin.size() != 1)
                return null;
            @Nullable JsonElement url = skin.get("url");
            if (url == null || !url.isJsonPrimitive())
                return null;
            return url.getAsString();
        } catch (RuntimeException exception) {
            return null;
        }
    }
}

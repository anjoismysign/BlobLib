package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackReader;
import io.github.anjoismysign.bloblib.utility.TextColor;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import io.papermc.paper.registry.set.RegistrySet;
import io.papermc.paper.registry.tag.TagKey;
import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Color;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Value readers shared by the {@link ComponentParser}s, so every component
 * accepts the same spelling for keys, registry entries, colors, text and
 * nested items.
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class ParserSupport {

    private ParserSupport() {
    }

    /**
     * @return whether {@code path} holds an integer or decimal number
     */
    public static boolean isNumber(@NotNull ConfigurationSection section,
                                   @NotNull String path) {
        Object value = section.get(path);
        return value instanceof Number;
    }

    /**
     * Reads {@code path} as a float, failing if it is set but not a number.
     *
     * @return the value, or {@code null} if {@code path} is not set
     */
    @Nullable
    public static Float getFloat(@NotNull ConfigurationSection section,
                                 @NotNull String path) {
        if (!section.contains(path))
            return null;
        if (!isNumber(section, path))
            throw new ConfigurationFieldException("'" + fullPath(section, path) + "' is not a number");
        return (float) section.getDouble(path);
    }

    /**
     * Reads {@code path} as an integer, failing if it is set but not an integer.
     *
     * @return the value, or {@code null} if {@code path} is not set
     */
    @Nullable
    public static Integer getInt(@NotNull ConfigurationSection section,
                                 @NotNull String path) {
        if (!section.contains(path))
            return null;
        if (!section.isInt(path))
            throw new ConfigurationFieldException("'" + fullPath(section, path) + "' is not an integer");
        return section.getInt(path);
    }

    /**
     * Reads {@code path} as a boolean, failing if it is set but not a boolean.
     *
     * @return the value, or {@code null} if {@code path} is not set
     */
    @Nullable
    public static Boolean getBoolean(@NotNull ConfigurationSection section,
                                     @NotNull String path) {
        if (!section.contains(path))
            return null;
        if (!section.isBoolean(path))
            throw new ConfigurationFieldException("'" + fullPath(section, path) + "' is not true or false");
        return section.getBoolean(path);
    }

    /**
     * Passes {@code path} to {@code consumer} as a float if it is set.
     */
    public static void readFloat(@NotNull ConfigurationSection section,
                                 @NotNull String path,
                                 @NotNull Consumer<Float> consumer) {
        @Nullable Float value = getFloat(section, path);
        if (value != null)
            consumer.accept(value);
    }

    /**
     * Passes {@code path} to {@code consumer} as an integer if it is set.
     */
    public static void readInt(@NotNull ConfigurationSection section,
                               @NotNull String path,
                               @NotNull Consumer<Integer> consumer) {
        @Nullable Integer value = getInt(section, path);
        if (value != null)
            consumer.accept(value);
    }

    /**
     * Passes {@code path} to {@code consumer} as a boolean if it is set.
     */
    public static void readBoolean(@NotNull ConfigurationSection section,
                                   @NotNull String path,
                                   @NotNull Consumer<Boolean> consumer) {
        @Nullable Boolean value = getBoolean(section, path);
        if (value != null)
            consumer.accept(value);
    }

    /**
     * Passes {@code path} to {@code consumer} as a namespaced key if it is set.
     */
    public static void readKey(@NotNull ConfigurationSection section,
                               @NotNull String path,
                               @NotNull Consumer<Key> consumer) {
        @Nullable Key value = getKey(section, path);
        if (value != null)
            consumer.accept(value);
    }

    /**
     * Parses a namespaced key. A value without a namespace uses {@code minecraft}.
     *
     * @param value the key, such as {@code "minecraft:stone"} or {@code "stone"}
     * @param path  the YAML path, for error messages
     */
    @NotNull
    public static Key key(@NotNull String value,
                          @NotNull String path) {
        try {
            return Key.key(value.toLowerCase(Locale.ROOT));
        } catch (InvalidKeyException exception) {
            throw new ConfigurationFieldException("'" + path + "' is not a valid namespaced key: " + value);
        }
    }

    /**
     * Reads {@code path} as a namespaced key.
     *
     * @return the key, or {@code null} if {@code path} is not set
     */
    @Nullable
    public static Key getKey(@NotNull ConfigurationSection section,
                             @NotNull String path) {
        String value = section.getString(path);
        return value == null ? null : key(value, fullPath(section, path));
    }

    /**
     * Looks up one registry entry by id.
     */
    @NotNull
    public static <T extends Keyed> T registryValue(@NotNull RegistryKey<T> registryKey,
                                                    @NotNull String value,
                                                    @NotNull String path) {
        T entry = RegistryAccess.registryAccess().getRegistry(registryKey).get(key(value, path));
        if (entry == null)
            throw new ConfigurationFieldException("'" + path + "' is not a valid " + registryKey.key().value() + ": " + value);
        return entry;
    }

    /**
     * Reads a set of registry entries, written as one id ({@code "stone"}),
     * one tag ({@code "#minecraft:logs"}) or a list of ids.
     *
     * @return the set, or {@code null} if {@code path} is not set
     */
    @Nullable
    public static <T extends Keyed> RegistryKeySet<T> getKeySet(@NotNull RegistryKey<T> registryKey,
                                                                @NotNull ConfigurationSection section,
                                                                @NotNull String path) {
        String full = fullPath(section, path);
        if (section.isList(path))
            return keySet(registryKey, section.getStringList(path), full);
        String value = section.getString(path);
        if (value == null)
            return null;
        return keySet(registryKey, value, full);
    }

    /**
     * Reads a set of registry entries written as one id or one {@code #tag}.
     */
    @NotNull
    public static <T extends Keyed> RegistryKeySet<T> keySet(@NotNull RegistryKey<T> registryKey,
                                                             @NotNull String value,
                                                             @NotNull String path) {
        if (value.startsWith("#"))
            return tag(registryKey, value.substring(1), path);
        return keySet(registryKey, List.of(value), path);
    }

    /**
     * Reads a set of registry entries written as a list of ids.
     */
    @NotNull
    public static <T extends Keyed> RegistryKeySet<T> keySet(@NotNull RegistryKey<T> registryKey,
                                                             @NotNull List<String> values,
                                                             @NotNull String path) {
        Registry<T> registry = RegistryAccess.registryAccess().getRegistry(registryKey);
        List<TypedKey<T>> keys = new ArrayList<>();
        for (String value : values) {
            Key key = key(value, path);
            if (registry.get(key) == null)
                throw new ConfigurationFieldException("'" + path + "' is not a valid " + registryKey.key().value() + ": " + value);
            keys.add(TypedKey.create(registryKey, key));
        }
        return RegistrySet.keySet(registryKey, keys);
    }

    /**
     * Looks up a registry tag, written with or without its leading {@code #}.
     */
    @NotNull
    public static <T extends Keyed> RegistryKeySet<T> tag(@NotNull RegistryKey<T> registryKey,
                                                          @NotNull String value,
                                                          @NotNull String path) {
        String id = value.startsWith("#") ? value.substring(1) : value;
        TagKey<T> tagKey = TagKey.create(registryKey, key(id, path));
        Registry<T> registry = RegistryAccess.registryAccess().getRegistry(registryKey);
        if (!registry.hasTag(tagKey))
            throw new ConfigurationFieldException("'" + path + "' is not a valid " + registryKey.key().value() + " tag: " + value);
        return registry.getTag(tagKey);
    }

    /**
     * Reads an enum constant, ignoring case and accepting {@code -} or spaces for {@code _}.
     */
    @NotNull
    public static <E extends Enum<E>> E enumValue(@NotNull Class<E> type,
                                                  @NotNull String value,
                                                  @NotNull String path) {
        String name = value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException exception) {
            throw new ConfigurationFieldException("'" + path + "' is not a valid " + type.getSimpleName() + ": " + value);
        }
    }

    /**
     * Parses a color written as {@code "R,G,B"}, {@code "#RRGGBB"},
     * {@code "0xRRGGBB"}, a decimal RGB integer, or a list of three 0-255 integers.
     */
    @NotNull
    public static Color color(@NotNull Object value,
                              @NotNull String path) {
        if (value instanceof Number number)
            return Color.fromRGB(number.intValue() & 0xFFFFFF);
        if (value instanceof List<?> list) {
            if (list.size() != 3 || !list.stream().allMatch(Number.class::isInstance))
                throw new ConfigurationFieldException("'" + path + "' is not a valid color: " + value);
            try {
                return Color.fromRGB(((Number) list.get(0)).intValue(),
                        ((Number) list.get(1)).intValue(),
                        ((Number) list.get(2)).intValue());
            } catch (IllegalArgumentException exception) {
                throw new ConfigurationFieldException("'" + path + "' is not a valid color: " + value);
            }
        }
        String text = String.valueOf(value).trim();
        try {
            if (text.startsWith("#"))
                return Color.fromRGB(Integer.parseInt(text.substring(1), 16) & 0xFFFFFF);
            if (text.startsWith("0x") || text.startsWith("0X"))
                return Color.fromRGB(Integer.parseInt(text.substring(2), 16) & 0xFFFFFF);
            if (text.contains(","))
                return ItemStackReader.parseColor(text.replace(" ", ""));
            return Color.fromRGB(Integer.parseInt(text) & 0xFFFFFF);
        } catch (IllegalArgumentException exception) {
            throw new ConfigurationFieldException("'" + path + "' is not a valid color: " + value);
        }
    }

    /**
     * Reads {@code path} as a color. See {@link #color(Object, String)}.
     *
     * @return the color, or {@code null} if {@code path} is not set
     */
    @Nullable
    public static Color getColor(@NotNull ConfigurationSection section,
                                 @NotNull String path) {
        Object value = section.get(path);
        return value == null ? null : color(value, fullPath(section, path));
    }

    /**
     * Reads {@code path} as a list of colors. See {@link #color(Object, String)}.
     */
    @NotNull
    public static List<Color> getColors(@NotNull ConfigurationSection section,
                                        @NotNull String path) {
        List<Color> colors = new ArrayList<>();
        String full = fullPath(section, path);
        for (Object value : section.getList(path, List.of())) {
            colors.add(color(value, full));
        }
        return colors;
    }

    /**
     * Turns a configured string into a text component: MiniMessage when
     * {@code miniMessage} is true, legacy {@code &} color codes otherwise.
     */
    @NotNull
    public static Component text(@NotNull String raw,
                                 boolean miniMessage) {
        if (miniMessage)
            return MiniMessage.miniMessage().deserialize(raw);
        return LegacyComponentSerializer.legacySection().deserialize(TextColor.PARSE(raw));
    }

    /**
     * @return whether the item section uses MiniMessage ({@code minimessage: true})
     */
    public static boolean isMiniMessage(@NotNull ConfigurationSection itemSection) {
        return itemSection.getBoolean("minimessage", false);
    }

    /**
     * Reads a nested item. It can be a full item section (read with
     * {@link ItemStackReader#OMNI_STACK}) or a material name.
     * <pre>{@code
     * UseRemainder: BOWL
     * UseRemainder:
     *   Material: BONE
     *   Amount: 2
     * }</pre>
     *
     * @return the item, or {@code null} if {@code path} is not set
     */
    @Nullable
    public static ItemStack getItem(@NotNull ConfigurationSection section,
                                    @NotNull String path) {
        ConfigurationSection itemSection = section.getConfigurationSection(path);
        if (itemSection != null)
            return ItemStackReader.OMNI_STACK(itemSection, null).getCopy();
        String material = section.getString(path);
        if (material == null)
            return null;
        return item(material, fullPath(section, path));
    }

    /**
     * Reads a list of nested items, written as a section whose children are
     * items (see {@link #getItem}) or as a list of material names.
     * <pre>{@code
     * BundleContents:
     *   - DIAMOND
     *   - EMERALD
     * BundleContents:
     *   First:
     *     Material: DIAMOND
     *     Amount: 2
     * }</pre>
     */
    @NotNull
    public static List<ItemStack> getItems(@NotNull ConfigurationSection section,
                                           @NotNull String path) {
        List<ItemStack> items = new ArrayList<>();
        String full = fullPath(section, path);
        if (section.isList(path)) {
            for (String material : section.getStringList(path)) {
                items.add(item(material, full));
            }
            return items;
        }
        ConfigurationSection itemsSection = section.getConfigurationSection(path);
        if (itemsSection == null)
            return items;
        for (String key : itemsSection.getKeys(false)) {
            ItemStack item = getItem(itemsSection, key);
            if (item != null)
                items.add(item);
        }
        return items;
    }

    @NotNull
    private static ItemStack item(@NotNull String material,
                                  @NotNull String path) {
        MemoryConfiguration configuration = new MemoryConfiguration();
        configuration.set("Material", material);
        if (!material.startsWith("HEAD-") && !material.startsWith("WM-") && !material.startsWith("IA-")
                && !material.startsWith("LA-") && Material.matchMaterial(material) == null)
            throw new ConfigurationFieldException("'" + path + "' is not a valid material: " + material);
        if (Material.getMaterial(material) == null && Material.matchMaterial(material) != null)
            configuration.set("Material", Material.matchMaterial(material).name());
        return ItemStackReader.OMNI_STACK(configuration, null).getCopy();
    }

    @NotNull
    private static String fullPath(@NotNull ConfigurationSection section,
                                   @NotNull String path) {
        String current = section.getCurrentPath();
        return current == null || current.isEmpty() ? path : current + "." + path;
    }
}

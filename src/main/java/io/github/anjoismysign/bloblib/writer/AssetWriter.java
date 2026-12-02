package io.github.anjoismysign.bloblib.writer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.anjoismysign.bloblib.area.Area;
import io.github.anjoismysign.bloblib.area.AreaIO;
import io.github.anjoismysign.bloblib.area.BoxArea;
import io.github.anjoismysign.bloblib.area.WorldGuardArea;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackWriter;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.github.anjoismysign.bloblib.positionable.Positionable;
import io.github.anjoismysign.bloblib.positionable.PositionableIO;
import io.github.anjoismysign.bloblib.translatable.TranslatableItem;
import io.github.anjoismysign.bloblib.utility.SerializationLib;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Writes BlobLib assets to YAML or JSON files, in the same format their managers read.
 * <p>
 * Every write takes a key and a {@link Path}:
 * <ul>
 *     <li>If the path is a {@code .yml}, {@code .yaml} or {@code .json} file, the asset is
 *     written inside it under the key. The key may hold dots, which nest sections the same
 *     way the asset managers concatenate them ({@code "Shop.Buttons.Close"}). The file is
 *     created if missing, and other assets inside it are kept. Its extension picks the format.</li>
 *     <li>Otherwise the path is a directory (created if missing), and the asset is written
 *     as the root of a new file named after the key, overwriting a previous one. The constant
 *     picks the format: {@link #YAML} writes {@code <key>.yml}, {@link #JSON} writes {@code <key>.json}.</li>
 * </ul>
 * Supported assets: TranslatableItems, TranslatablePositionables, TranslatableAreas and BlobInventories.
 */
public enum AssetWriter {
    YAML(".yml"),
    JSON(".json");

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    @NotNull
    private final String extension;

    AssetWriter(@NotNull String extension) {
        this.extension = extension;
    }

    /**
     * @return the extension of the files written to a directory, such as {@code ".yml"}
     */
    @NotNull
    public String getExtension() {
        return extension;
    }

    /**
     * Writes a TranslatableItem made from an ItemStack, with text as MiniMessage.
     *
     * @see #writeTranslatableItem(ItemStack, String, Path, TextFormat)
     */
    public void writeTranslatableItem(@NotNull ItemStack itemStack,
                                      @NotNull String key,
                                      @NotNull Path path) {
        writeTranslatableItem(itemStack, key, path, TextFormat.MINI_MESSAGE);
    }

    /**
     * Writes a TranslatableItem made from an ItemStack. See {@link ItemStackWriter}
     * for how the ItemStack is mapped.
     *
     * @param itemStack The ItemStack the TranslatableItem builds
     * @param key       The key of the TranslatableItem
     * @param path      The file to write into, or the directory to write a new file at
     * @param format    How text is written: MiniMessage or legacy {@code &} codes
     */
    public void writeTranslatableItem(@NotNull ItemStack itemStack,
                                      @NotNull String key,
                                      @NotNull Path path,
                                      @NotNull TextFormat format) {
        Objects.requireNonNull(itemStack, "'itemStack' cannot be null");
        Objects.requireNonNull(format, "'format' cannot be null");
        write(path, key, section -> ItemStackWriter.write(itemStack, section.createSection("ItemStack"), format));
    }

    /**
     * Writes a TranslatablePositionable whose Display is its key.
     *
     * @see #writeTranslatablePositionable(Positionable, String, String, Path)
     */
    public void writeTranslatablePositionable(@NotNull Positionable positionable,
                                              @NotNull String key,
                                              @NotNull Path path) {
        writeTranslatablePositionable(positionable, key, key, path);
    }

    /**
     * Writes a TranslatablePositionable. Yaw and Pitch are written for a Spatial,
     * and World as well for a Locatable.
     *
     * @param positionable The position
     * @param key          The key of the TranslatablePositionable
     * @param display      The display name of the TranslatablePositionable
     * @param path         The file to write into, or the directory to write a new file at
     */
    public void writeTranslatablePositionable(@NotNull Positionable positionable,
                                              @NotNull String key,
                                              @NotNull String display,
                                              @NotNull Path path) {
        Objects.requireNonNull(positionable, "'positionable' cannot be null");
        Objects.requireNonNull(display, "'display' cannot be null");
        write(path, key, section -> {
            section.set("Display", display);
            PositionableIO.INSTANCE.write(section, positionable);
        });
    }

    /**
     * Writes a TranslatableArea whose Display is its key.
     *
     * @see #writeTranslatableArea(Area, String, String, Path)
     */
    public void writeTranslatableArea(@NotNull Area area,
                                      @NotNull String key,
                                      @NotNull Path path) {
        writeTranslatableArea(area, key, key, path);
    }

    /**
     * Writes a TranslatableArea, either a {@link BoxArea} (Min, Max) or a
     * {@link WorldGuardArea} (Id).
     *
     * @param area    The area
     * @param key     The key of the TranslatableArea
     * @param display The display name of the TranslatableArea
     * @param path    The file to write into, or the directory to write a new file at
     */
    public void writeTranslatableArea(@NotNull Area area,
                                      @NotNull String key,
                                      @NotNull String display,
                                      @NotNull Path path) {
        Objects.requireNonNull(area, "'area' cannot be null");
        Objects.requireNonNull(display, "'display' cannot be null");
        if (!(area instanceof BoxArea) && !(area instanceof WorldGuardArea))
            throw new IllegalArgumentException("Cannot write a " + area.getClass().getName() + " as a TranslatableArea");
        write(path, key, section -> {
            section.set("Display", display);
            switch (area) {
                case BoxArea boxArea -> AreaIO.INSTANCE.write(section, boxArea);
                case WorldGuardArea worldGuardArea -> {
                    section.set("World", worldGuardArea.worldName());
                    section.set("Id", worldGuardArea.id());
                    if (worldGuardArea.blockVectorCenter() != null)
                        section.set("Center", SerializationLib.serialize(worldGuardArea.blockVectorCenter()));
                }
                default -> throw new IllegalStateException();
            }
        });
    }

    /**
     * Writes a BlobInventory whose Title is its key.
     *
     * @see #writeBlobInventory(Inventory, String, String, Path)
     */
    public void writeBlobInventory(@NotNull Inventory inventory,
                                   @NotNull String key,
                                   @NotNull Path path) {
        writeBlobInventory(inventory, key, key, path);
    }

    /**
     * Writes a BlobInventory, with the text of its non-TranslatableItem buttons as MiniMessage.
     *
     * @see #writeBlobInventory(Inventory, String, String, Path, TextFormat)
     */
    public void writeBlobInventory(@NotNull Inventory inventory,
                                   @NotNull String key,
                                   @NotNull String title,
                                   @NotNull Path path) {
        writeBlobInventory(inventory, key, title, path, TextFormat.MINI_MESSAGE);
    }

    /**
     * Writes a BlobInventory made from an Inventory's contents.
     * <p>
     * Slots that hold the same ItemStack become one button, and buttons are keyed
     * 1, 2, 3... in the order their first slot appears. An item that is a
     * TranslatableItem (see {@link TranslatableItem#byItemStack}) is written as its
     * identifier, with {@code Amount} if it differs from the TranslatableItem's.
     * Any other item is written as a full {@code ItemStack} section through
     * {@link ItemStackWriter}. Empty slots are left out.
     *
     * @param inventory The inventory, with a size of 9 to 54 that is a multiple of 9
     * @param key       The key of the BlobInventory
     * @param title     The title of the BlobInventory, with legacy {@code &} color codes
     * @param path      The file to write into, or the directory to write a new file at
     * @param format    How the text of non-TranslatableItem buttons is written:
     *                  MiniMessage or legacy {@code &} codes
     */
    public void writeBlobInventory(@NotNull Inventory inventory,
                                   @NotNull String key,
                                   @NotNull String title,
                                   @NotNull Path path,
                                   @NotNull TextFormat format) {
        Objects.requireNonNull(inventory, "'inventory' cannot be null");
        Objects.requireNonNull(title, "'title' cannot be null");
        Objects.requireNonNull(format, "'format' cannot be null");
        int size = inventory.getSize();
        if (size < 9 || size > 54 || size % 9 != 0)
            throw new IllegalArgumentException("Inventory size must be 9, 18, 27, 36, 45 or 54, but is " + size);
        Map<Object, Button> buttons = new LinkedHashMap<>();
        for (int slot = 0; slot < size; slot++) {
            @Nullable ItemStack item = inventory.getItem(slot);
            if (item == null || item.isEmpty())
                continue;
            @Nullable TranslatableItem translatableItem = TranslatableItem.byItemStack(item);
            Object identity = translatableItem == null
                    ? item.clone()
                    : new TranslatableIdentity(translatableItem.identifier(), item.getAmount());
            buttons.computeIfAbsent(identity, ignored -> new Button(item, translatableItem)).slots.add(slot);
        }
        write(path, key, section -> {
            section.set("Title", title);
            section.set("Size", size);
            ConfigurationSection buttonsSection = section.createSection("Buttons");
            int index = 1;
            for (Button button : buttons.values()) {
                ConfigurationSection buttonSection = buttonsSection.createSection(String.valueOf(index++));
                if (button.translatableItem != null) {
                    buttonSection.set("ItemStack", button.translatableItem.identifier());
                    if (button.item.getAmount() != button.translatableItem.get().getAmount())
                        buttonSection.set("Amount", button.item.getAmount());
                } else {
                    ItemStackWriter.write(button.item, buttonSection.createSection("ItemStack"), format);
                }
                buttonSection.set("Slot", slots(button.slots));
            }
        });
    }

    private record TranslatableIdentity(@NotNull String identifier, int amount) {
    }

    private static final class Button {
        @NotNull
        private final ItemStack item;
        @Nullable
        private final TranslatableItem translatableItem;
        private final List<Integer> slots = new ArrayList<>();

        private Button(@NotNull ItemStack item,
                       @Nullable TranslatableItem translatableItem) {
            this.item = item;
            this.translatableItem = translatableItem;
        }
    }

    /**
     * Joins ascending slots into the ranges {@link io.github.anjoismysign.bloblib.utility.IntegerRange} reads,
     * such as {@code "0-8,13,45-53"}.
     */
    @NotNull
    static String slots(@NotNull List<Integer> slots) {
        StringBuilder builder = new StringBuilder();
        int index = 0;
        while (index < slots.size()) {
            int start = slots.get(index);
            int end = start;
            while (index + 1 < slots.size() && slots.get(index + 1) == end + 1) {
                end = slots.get(++index);
            }
            if (!builder.isEmpty())
                builder.append(',');
            builder.append(start);
            if (end != start)
                builder.append('-').append(end);
            index++;
        }
        return builder.toString();
    }

    private void write(@NotNull Path path,
                       @NotNull String key,
                       @NotNull Consumer<ConfigurationSection> writer) {
        Objects.requireNonNull(path, "'path' cannot be null");
        Objects.requireNonNull(key, "'key' cannot be null");
        if (key.isBlank())
            throw new IllegalArgumentException("'key' cannot be blank");
        try {
            @Nullable AssetWriter fileFormat = fileFormat(path);
            if (fileFormat != null) {
                @Nullable Path parent = path.toAbsolutePath().getParent();
                if (parent != null)
                    Files.createDirectories(parent);
                YamlConfiguration configuration = Files.isRegularFile(path)
                        ? load(path)
                        : new YamlConfiguration();
                configuration.set(key, null);
                writer.accept(configuration.createSection(key));
                fileFormat.save(configuration, path);
                return;
            }
            if (Files.exists(path) && !Files.isDirectory(path))
                throw new IllegalArgumentException("'" + path + "' is neither a .yml, .yaml or .json file nor a directory");
            Files.createDirectories(path);
            YamlConfiguration configuration = new YamlConfiguration();
            writer.accept(configuration);
            save(configuration, path.resolve(key + extension));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * @return the format of a file path by its extension, or null if it is not an asset file
     */
    @Nullable
    private static AssetWriter fileFormat(@NotNull Path path) {
        @Nullable Path fileName = path.getFileName();
        if (fileName == null || Files.isDirectory(path))
            return null;
        String name = fileName.toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".yml") || name.endsWith(".yaml"))
            return YAML;
        if (name.endsWith(".json"))
            return JSON;
        return null;
    }

    /**
     * Loads a YAML or JSON file. JSON is read by the YAML parser too, which is
     * also how the asset managers load it.
     */
    @NotNull
    private static YamlConfiguration load(@NotNull Path path) throws IOException {
        YamlConfiguration configuration = new YamlConfiguration();
        try {
            configuration.loadFromString(Files.readString(path, StandardCharsets.UTF_8));
        } catch (org.bukkit.configuration.InvalidConfigurationException exception) {
            throw new IllegalArgumentException("'" + path + "' is not valid YAML or JSON", exception);
        }
        return configuration;
    }

    private void save(@NotNull YamlConfiguration configuration,
                      @NotNull Path file) throws IOException {
        String content = switch (this) {
            case YAML -> configuration.saveToString();
            case JSON -> GSON.toJson(toMap(configuration)) + System.lineSeparator();
        };
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    @NotNull
    private static Map<String, Object> toMap(@NotNull ConfigurationSection section) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            map.put(key, value instanceof ConfigurationSection child ? toMap(child) : value);
        }
        return map;
    }
}

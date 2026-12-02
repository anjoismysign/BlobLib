package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.MapDecorations;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.map.MapCursor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:map_decorations}: icons shown on a filled map. Each child is
 * one icon with {@code Type} (map decoration type id), {@code X}, {@code Z}
 * (world coordinates) and {@code Rotation} (0 to 360, default 0).
 * <pre>{@code
 * MapDecorations:
 *   Treasure:
 *     Type: "minecraft:red_x"
 *     X: 120
 *     Z: -45
 *     Rotation: 180
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class MapDecorationsComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection decorationsSection = section.getConfigurationSection("MapDecorations");
        if (decorationsSection == null)
            return;
        Map<String, MapDecorations.DecorationEntry> entries = new LinkedHashMap<>();
        for (String key : decorationsSection.getKeys(false)) {
            ConfigurationSection entrySection = decorationsSection.getConfigurationSection(key);
            if (entrySection == null)
                continue;
            String path = "MapDecorations." + key;
            @Nullable String type = entrySection.getString("Type");
            if (type == null)
                throw new ConfigurationFieldException("'" + path + ".Type' is not set");
            MapCursor.Type cursorType = ParserSupport.registryValue(RegistryKey.MAP_DECORATION_TYPE, type, path + ".Type");
            entries.put(key, MapDecorations.decorationEntry(cursorType,
                    entrySection.getDouble("X"),
                    entrySection.getDouble("Z"),
                    (float) entrySection.getDouble("Rotation", 0)));
        }
        builder.data(DataComponentTypes.MAP_DECORATIONS, MapDecorations.mapDecorations(entries));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var decorations = WriterSupport.data(itemStack, DataComponentTypes.MAP_DECORATIONS);
        if (decorations == null)
            return;
        ConfigurationSection decorationsSection = section.createSection("MapDecorations");
        decorations.decorations().forEach((key, entry) -> {
            ConfigurationSection entrySection = decorationsSection.createSection(key);
            entrySection.set("Type", WriterSupport.id(RegistryKey.MAP_DECORATION_TYPE, entry.type()));
            entrySection.set("X", entry.x());
            entrySection.set("Z", entry.z());
            entrySection.set("Rotation", (double) entry.rotation());
        });
    }
}

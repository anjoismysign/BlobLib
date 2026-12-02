package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemContainerContents;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:container}: items in a container item's slots (0 to 255).
 * Written as a section keyed by slot number, each an item (material name or full
 * item section), or as a list of material names filling slots from 0.
 * <pre>{@code
 * Container:
 *   '0': APPLE
 *   '4':
 *     Material: DIAMOND
 *     Amount: 3
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class ContainerComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        List<ItemStack> contents;
        if (section.isList("Container")) {
            contents = ParserSupport.getItems(section, "Container");
        } else {
            ConfigurationSection containerSection = section.getConfigurationSection("Container");
            if (containerSection == null)
                return;
            TreeMap<Integer, ItemStack> bySlot = new TreeMap<>();
            for (String key : containerSection.getKeys(false)) {
                int slot;
                try {
                    slot = Integer.parseInt(key);
                } catch (NumberFormatException exception) {
                    throw new ConfigurationFieldException("'Container." + key + "' is not a slot number");
                }
                if (slot < 0 || slot > 255)
                    throw new ConfigurationFieldException("'Container." + key + "' is outside slots 0 to 255");
                ItemStack item = ParserSupport.getItem(containerSection, key);
                if (item != null)
                    bySlot.put(slot, item);
            }
            contents = new ArrayList<>();
            int last = bySlot.isEmpty() ? -1 : bySlot.lastKey();
            for (int slot = 0; slot <= last; slot++) {
                contents.add(bySlot.getOrDefault(slot, ItemStack.empty()));
            }
        }
        builder.data(DataComponentTypes.CONTAINER, ItemContainerContents.containerContents(contents));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var container = WriterSupport.data(itemStack, DataComponentTypes.CONTAINER);
        if (container == null)
            return;
        ConfigurationSection containerSection = section.createSection("Container");
        List<ItemStack> contents = container.contents();
        for (int slot = 0; slot < contents.size(); slot++) {
            ItemStack item = contents.get(slot);
            if (item != null && !item.isEmpty())
                WriterSupport.item(containerSection, String.valueOf(slot), item, format);
        }
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Repairable;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:repairable}: items that repair this one in an anvil (item id,
 * list of ids, or {@code #tag}), directly or under {@code Items}.
 * <pre>{@code
 * Repairable: "minecraft:stick"
 *
 * Repairable:
 *   Items: "#minecraft:planks"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class RepairableComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection repairableSection = section.getConfigurationSection("Repairable");
        @Nullable RegistryKeySet<ItemType> items = repairableSection != null
                ? ParserSupport.getKeySet(RegistryKey.ITEM, repairableSection, "Items")
                : ParserSupport.getKeySet(RegistryKey.ITEM, section, "Repairable");
        if (items != null)
            builder.data(DataComponentTypes.REPAIRABLE, Repairable.repairable(items));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.REPAIRABLE);
        if (v != null)
            section.set("Repairable", WriterSupport.keySet(v.types()));
    }
}

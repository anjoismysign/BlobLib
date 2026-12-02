package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.SeededContainerLoot;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:container_loot}: unresolved loot table of a container item.
 * {@code LootTable} is required; {@code Seed} is optional (0 or absent picks a random seed).
 * <pre>{@code
 * ContainerLoot:
 *   LootTable: "minecraft:chests/desert_pyramid"
 *   Seed: 12345
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class ContainerLootComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection lootSection = section.getConfigurationSection("ContainerLoot");
        if (lootSection == null)
            return;
        @Nullable Key lootTable = ParserSupport.getKey(lootSection, "LootTable");
        if (lootTable == null)
            throw new ConfigurationFieldException("'ContainerLoot.LootTable' is not set");
        SeededContainerLoot.Builder loot = SeededContainerLoot.seededContainerLoot(lootTable);
        if (lootSection.contains("Seed"))
            loot.seed(lootSection.getLong("Seed"));
        builder.data(DataComponentTypes.CONTAINER_LOOT, loot.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var loot = WriterSupport.data(itemStack, DataComponentTypes.CONTAINER_LOOT);
        if (loot == null)
            return;
        ConfigurationSection lootSection = section.createSection("ContainerLoot");
        lootSection.set("LootTable", WriterSupport.key(loot.lootTable()));
        lootSection.set("Seed", loot.seed());
    }
}

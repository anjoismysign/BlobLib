package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.block.BlockPredicate;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.item.ItemAdventurePredicate;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:can_break} ({@code CanBreak}) and {@code minecraft:can_place_on}
 * ({@code CanPlaceOn}): blocks the item may break, or be placed on, in Adventure mode.
 * Written as a list where each entry is one block predicate (a block id or a
 * {@code #tag}), or as a section of predicates, each with {@code Blocks}
 * (id, list of ids, or {@code #tag}). Paper only exposes the blocks test of a
 * block predicate, so block state, NBT and component tests are not supported.
 * <pre>{@code
 * CanBreak:
 *   - "#minecraft:logs"
 *   - "minecraft:stone"
 * CanPlaceOn:
 *   Ores:
 *     Blocks: ["minecraft:iron_ore", "minecraft:gold_ore"]
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class AdventurePredicateComponentParser implements ComponentParser {

    private final String path;
    private final DataComponentType.Valued<ItemAdventurePredicate> type;

    /**
     * @param path the YAML key
     * @param type the component it sets
     */
    public AdventurePredicateComponentParser(@NotNull String path,
                                             @NotNull DataComponentType.Valued<ItemAdventurePredicate> type) {
        this.path = path;
        this.type = type;
    }

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.contains(path))
            return;
        List<BlockPredicate> predicates = new ArrayList<>();
        if (section.isList(path)) {
            for (String entry : section.getStringList(path)) {
                predicates.add(BlockPredicate.predicate().blocks(ParserSupport.keySet(RegistryKey.BLOCK, entry, path)).build());
            }
        } else if (section.isString(path)) {
            predicates.add(BlockPredicate.predicate().blocks(ParserSupport.keySet(RegistryKey.BLOCK, section.getString(path), path)).build());
        } else {
            ConfigurationSection predicatesSection = section.getConfigurationSection(path);
            if (predicatesSection == null)
                throw new ConfigurationFieldException("'" + path + "' is not a list or a section");
            for (String key : predicatesSection.getKeys(false)) {
                ConfigurationSection predicateSection = predicatesSection.getConfigurationSection(key);
                if (predicateSection == null)
                    continue;
                predicates.add(BlockPredicate.predicate()
                        .blocks(ParserSupport.getKeySet(RegistryKey.BLOCK, predicateSection, "Blocks"))
                        .build());
            }
        }
        builder.data(type, ItemAdventurePredicate.itemAdventurePredicate(predicates));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var predicate = WriterSupport.data(itemStack, type);
        if (predicate == null)
            return;
        ConfigurationSection predicatesSection = section.createSection(path);
        int index = 1;
        for (BlockPredicate blockPredicate : predicate.predicates()) {
            ConfigurationSection predicateSection = predicatesSection.createSection(String.valueOf(index++));
            if (blockPredicate.blocks() != null)
                predicateSection.set("Blocks", WriterSupport.keySet(blockPredicate.blocks()));
        }
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.item.Tool;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import io.papermc.paper.registry.tag.TagKey;
import net.kyori.adventure.util.TriState;
import org.bukkit.block.BlockType;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;

/**
 * {@code minecraft:tool}: mining behaviour.
 * <ul>
 *     <li>{@code DefaultMiningSpeed}: defaults to 1.0.</li>
 *     <li>{@code DamagePerBlock}: durability lost per block, defaults to 1.</li>
 *     <li>{@code CanDestroyBlocksInCreative}: defaults to true.</li>
 *     <li>{@code Rules}: checked in order. Each has {@code Blocks} (a block id,
 *     a list of block ids, or a block tag such as {@code "#minecraft:mineable/pickaxe"};
 *     a bare tag name still works), and optional {@code Speed} and {@code CorrectForDrops}.</li>
 * </ul>
 * <pre>{@code
 * Tool:
 *   DefaultMiningSpeed: 1.0
 *   DamagePerBlock: 1
 *   CanDestroyBlocksInCreative: false
 *   Rules:
 *     Pickaxe:
 *       Blocks: "#minecraft:mineable/pickaxe"
 *       Speed: 8.0
 *       CorrectForDrops: true
 *     Glass:
 *       Blocks:
 *         - "minecraft:glass"
 *         - "minecraft:tinted_glass"
 *       Speed: 20
 * }</pre>
 */
@SuppressWarnings("UnstableApiUsage")
public final class ToolComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection toolSection = section.getConfigurationSection("Tool");
        if (toolSection == null)
            return;
        var tool = Tool.tool();
        if (toolSection.isInt("DamagePerBlock"))
            tool.damagePerBlock(toolSection.getInt("DamagePerBlock"));
        @Nullable Float defaultMiningSpeed = ParserSupport.getFloat(toolSection, "DefaultMiningSpeed");
        if (defaultMiningSpeed != null)
            tool.defaultMiningSpeed(defaultMiningSpeed);
        if (toolSection.isBoolean("CanDestroyBlocksInCreative"))
            tool.canDestroyBlocksInCreative(toolSection.getBoolean("CanDestroyBlocksInCreative"));
        ConfigurationSection rulesSection = toolSection.getConfigurationSection("Rules");
        if (rulesSection != null) {
            for (String ruleSectionName : rulesSection.getKeys(false)) {
                ConfigurationSection ruleSection = rulesSection.getConfigurationSection(ruleSectionName);
                if (ruleSection == null)
                    continue;
                @Nullable RegistryKeySet<BlockType> blocks = blocks(ruleSection, "Tool.Rules." + ruleSectionName + ".Blocks");
                if (blocks == null)
                    continue;
                @Nullable Float speed = ParserSupport.getFloat(ruleSection, "Speed");
                TriState correctForDrops = ruleSection.isBoolean("CorrectForDrops")
                        ? TriState.byBoolean(ruleSection.getBoolean("CorrectForDrops"))
                        : TriState.NOT_SET;
                tool.addRule(Tool.rule(blocks, speed, correctForDrops));
            }
        }
        builder.tool(tool.build());
    }

    @Nullable
    private static RegistryKeySet<BlockType> blocks(@NotNull ConfigurationSection ruleSection,
                                                    @NotNull String path) {
        if (ruleSection.isList("Blocks"))
            return ParserSupport.getKeySet(RegistryKey.BLOCK, ruleSection, "Blocks");
        @Nullable String value = ruleSection.getString("Blocks");
        if (value == null)
            return null;
        if (value.startsWith("#"))
            return ParserSupport.tag(RegistryKey.BLOCK, value, path);
        // A bare value was historically a tag name; keep that, else treat it as a block id
        TagKey<BlockType> tagKey = TagKey.create(RegistryKey.BLOCK, ParserSupport.key(value, path));
        if (RegistryAccess.registryAccess().getRegistry(RegistryKey.BLOCK).hasTag(tagKey))
            return ParserSupport.tag(RegistryKey.BLOCK, value, path);
        return ParserSupport.keySet(RegistryKey.BLOCK, value, path);
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var tool = WriterSupport.data(itemStack, DataComponentTypes.TOOL);
        if (tool == null)
            return;
        ConfigurationSection toolSection = section.createSection("Tool");
        toolSection.set("DefaultMiningSpeed", (double) tool.defaultMiningSpeed());
        toolSection.set("DamagePerBlock", tool.damagePerBlock());
        toolSection.set("CanDestroyBlocksInCreative", tool.canDestroyBlocksInCreative());
        if (tool.rules().isEmpty())
            return;
        ConfigurationSection rulesSection = toolSection.createSection("Rules");
        int index = 1;
        for (Tool.Rule rule : tool.rules()) {
            ConfigurationSection ruleSection = rulesSection.createSection(String.valueOf(index++));
            ruleSection.set("Blocks", WriterSupport.keySet(rule.blocks()));
            if (rule.speed() != null)
                ruleSection.set("Speed", (double) rule.speed());
            if (rule.correctForDrops() != TriState.NOT_SET)
                ruleSection.set("CorrectForDrops", rule.correctForDrops() == TriState.TRUE);
        }
    }
}

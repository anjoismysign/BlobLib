package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.item.Tool;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.tag.Tag;
import io.papermc.paper.registry.tag.TagKey;
import net.kyori.adventure.util.TriState;
import org.bukkit.Registry;
import org.bukkit.block.BlockType;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:tool}: mining behaviour.
 * <pre>{@code
 * Tool:
 *   DefaultMiningSpeed: 1.0
 *   DamagePerBlock: 1
 *   Rules:
 *     Pickaxe:
 *       Blocks: "minecraft:mineable/pickaxe"
 *       Speed: 8.0
 *       CorrectForDrops: true
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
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
        if (toolSection.isDouble("DefaultMiningSpeed"))
            tool.defaultMiningSpeed((float) toolSection.getDouble("DefaultMiningSpeed"));
        ConfigurationSection rulesSection = toolSection.getConfigurationSection("Rules");
        if (rulesSection != null) {
            for (String ruleSectionName : rulesSection.getKeys(false)) {
                ConfigurationSection ruleSection = rulesSection.getConfigurationSection(ruleSectionName);
                if (ruleSection == null)
                    continue;
                String path = "Tool." + ruleSectionName;
                @Nullable String blocks = ruleSection.getString("Blocks");
                if (blocks == null)
                    continue;
                RegistryKey<BlockType> registryKey = RegistryKey.BLOCK;
                TagKey<BlockType> tagKey = registryKey.tagKey(blocks);
                Registry<BlockType> registry = RegistryAccess.registryAccess().getRegistry(registryKey);
                if (!registry.hasTag(tagKey))
                    throw new ConfigurationFieldException("'" + path + ".Blocks' is not valid: " + blocks);
                Tag<BlockType> tag = registry.getTag(tagKey);
                @Nullable Float speed = ruleSection.isDouble("Speed") ? (float) ruleSection.getDouble("Speed") : null;
                TriState correctForDrops = TriState.byBoolean(ruleSection.getBoolean("CorrectForDrops", false));
                tool.addRule(Tool.rule(tag, speed, correctForDrops));
            }
        }
        builder.tool(tool.build());
    }
}

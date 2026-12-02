package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BlocksAttacks;
import io.papermc.paper.datacomponent.item.blocksattacks.DamageReduction;
import io.papermc.paper.datacomponent.item.blocksattacks.ItemDamageFunction;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.damage.DamageType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code minecraft:blocks_attacks}: the item blocks attacks like a shield.
 * <ul>
 *     <li>{@code BlockDelaySeconds} (0), {@code DisableCooldownScale} (1).</li>
 *     <li>{@code DamageReductions}: rules, each with optional {@code Types}
 *     (damage type id, list of ids, or {@code #tag}; all types by default),
 *     required {@code Base} and {@code Factor}, and {@code HorizontalBlockingAngle} (90).</li>
 *     <li>{@code ItemDamage}: {@code Threshold} (0), {@code Base} (0), {@code Factor} (1.5).</li>
 *     <li>{@code BlockSound}, {@code DisabledSound}: sound event ids.</li>
 *     <li>{@code BypassedBy}: damage type tag that ignores the block.</li>
 * </ul>
 * <pre>{@code
 * BlocksAttacks:
 *   BlockDelaySeconds: 0.25
 *   DisableCooldownScale: 0
 *   DamageReductions:
 *     Melee:
 *       Types: ["minecraft:mob_attack", "minecraft:arrow"]
 *       Base: 0
 *       Factor: 0.5
 *   ItemDamage:
 *     Threshold: 3
 *     Base: 1
 *     Factor: 1
 *   BlockSound: "minecraft:block.anvil.place"
 *   BypassedBy: "#minecraft:bypasses_shield"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class BlocksAttacksComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection blocksSection = section.getConfigurationSection("BlocksAttacks");
        if (blocksSection == null)
            return;
        BlocksAttacks.Builder blocks = BlocksAttacks.blocksAttacks();
        ParserSupport.readFloat(blocksSection, "BlockDelaySeconds", blocks::blockDelaySeconds);
        ParserSupport.readFloat(blocksSection, "DisableCooldownScale", blocks::disableCooldownScale);
        ConfigurationSection reductionsSection = blocksSection.getConfigurationSection("DamageReductions");
        if (reductionsSection != null) {
            List<DamageReduction> reductions = new ArrayList<>();
            for (String key : reductionsSection.getKeys(false)) {
                ConfigurationSection reductionSection = reductionsSection.getConfigurationSection(key);
                if (reductionSection == null)
                    continue;
                String path = "BlocksAttacks.DamageReductions." + key;
                DamageReduction.Builder reduction = DamageReduction.damageReduction();
                @Nullable RegistryKeySet<DamageType> types = ParserSupport.getKeySet(RegistryKey.DAMAGE_TYPE, reductionSection, "Types");
                if (types != null)
                    reduction.type(types);
                @Nullable Float base = ParserSupport.getFloat(reductionSection, "Base");
                @Nullable Float factor = ParserSupport.getFloat(reductionSection, "Factor");
                if (base == null || factor == null)
                    throw new ConfigurationFieldException("'" + path + "' needs both 'Base' and 'Factor'");
                reduction.base(base);
                reduction.factor(factor);
                ParserSupport.readFloat(reductionSection, "HorizontalBlockingAngle", reduction::horizontalBlockingAngle);
                reductions.add(reduction.build());
            }
            blocks.damageReductions(reductions);
        }
        ConfigurationSection itemDamageSection = blocksSection.getConfigurationSection("ItemDamage");
        if (itemDamageSection != null) {
            ItemDamageFunction.Builder itemDamage = ItemDamageFunction.itemDamageFunction();
            ParserSupport.readFloat(itemDamageSection, "Threshold", itemDamage::threshold);
            ParserSupport.readFloat(itemDamageSection, "Base", itemDamage::base);
            ParserSupport.readFloat(itemDamageSection, "Factor", itemDamage::factor);
            blocks.itemDamage(itemDamage.build());
        }
        ParserSupport.readKey(blocksSection, "BlockSound", blocks::blockSound);
        ParserSupport.readKey(blocksSection, "DisabledSound", blocks::disableSound);
        @Nullable String bypassedBy = blocksSection.getString("BypassedBy");
        if (bypassedBy != null)
            blocks.bypassedBy(ParserSupport.tag(RegistryKey.DAMAGE_TYPE, bypassedBy, "BlocksAttacks.BypassedBy"));
        builder.data(DataComponentTypes.BLOCKS_ATTACKS, blocks.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var blocks = WriterSupport.data(itemStack, DataComponentTypes.BLOCKS_ATTACKS);
        if (blocks == null)
            return;
        ConfigurationSection blocksSection = section.createSection("BlocksAttacks");
        blocksSection.set("BlockDelaySeconds", (double) blocks.blockDelaySeconds());
        blocksSection.set("DisableCooldownScale", (double) blocks.disableCooldownScale());
        if (!blocks.damageReductions().isEmpty()) {
            ConfigurationSection reductionsSection = blocksSection.createSection("DamageReductions");
            int index = 1;
            for (DamageReduction reduction : blocks.damageReductions()) {
                ConfigurationSection reductionSection = reductionsSection.createSection(String.valueOf(index++));
                if (reduction.type() != null)
                    reductionSection.set("Types", WriterSupport.keySet(reduction.type()));
                reductionSection.set("Base", (double) reduction.base());
                reductionSection.set("Factor", (double) reduction.factor());
                reductionSection.set("HorizontalBlockingAngle", (double) reduction.horizontalBlockingAngle());
            }
        }
        ConfigurationSection itemDamageSection = blocksSection.createSection("ItemDamage");
        itemDamageSection.set("Threshold", (double) blocks.itemDamage().threshold());
        itemDamageSection.set("Base", (double) blocks.itemDamage().base());
        itemDamageSection.set("Factor", (double) blocks.itemDamage().factor());
        WriterSupport.setKey(blocksSection, "BlockSound", blocks.blockSound());
        WriterSupport.setKey(blocksSection, "DisabledSound", blocks.disableSound());
        // BypassedBy is read as a tag only
        if (blocks.bypassedBy() != null && WriterSupport.isTag(blocks.bypassedBy()))
            blocksSection.set("BypassedBy", WriterSupport.tag(blocks.bypassedBy()));
    }
}

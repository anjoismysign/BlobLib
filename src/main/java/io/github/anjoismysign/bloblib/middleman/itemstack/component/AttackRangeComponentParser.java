package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.AttackRange;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:attack_range}: attack reach and hitbox margin of a weapon.
 * All fields are optional: {@code MinReach} (0.0), {@code MaxReach} (3.0),
 * {@code MinCreativeReach} (0.0), {@code MaxCreativeReach} (5.0), all 0 to 64;
 * {@code HitboxMargin} (0.3, 0 to 1); {@code MobFactor} (1.0, 0 to 2).
 * <pre>{@code
 * AttackRange:
 *   MaxReach: 5.0
 *   MaxCreativeReach: 6.0
 *   HitboxMargin: 0.1
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class AttackRangeComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection rangeSection = section.getConfigurationSection("AttackRange");
        if (rangeSection == null)
            return;
        AttackRange.Builder range = AttackRange.attackRange();
        ParserSupport.readFloat(rangeSection, "MinReach", range::minReach);
        ParserSupport.readFloat(rangeSection, "MaxReach", range::maxReach);
        ParserSupport.readFloat(rangeSection, "MinCreativeReach", range::minCreativeReach);
        ParserSupport.readFloat(rangeSection, "MaxCreativeReach", range::maxCreativeReach);
        ParserSupport.readFloat(rangeSection, "HitboxMargin", range::hitboxMargin);
        ParserSupport.readFloat(rangeSection, "MobFactor", range::mobFactor);
        builder.data(DataComponentTypes.ATTACK_RANGE, range.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var range = WriterSupport.data(itemStack, DataComponentTypes.ATTACK_RANGE);
        if (range == null)
            return;
        ConfigurationSection rangeSection = section.createSection("AttackRange");
        rangeSection.set("MinReach", (double) range.minReach());
        rangeSection.set("MaxReach", (double) range.maxReach());
        rangeSection.set("MinCreativeReach", (double) range.minCreativeReach());
        rangeSection.set("MaxCreativeReach", (double) range.maxCreativeReach());
        rangeSection.set("HitboxMargin", (double) range.hitboxMargin());
        rangeSection.set("MobFactor", (double) range.mobFactor());
    }
}

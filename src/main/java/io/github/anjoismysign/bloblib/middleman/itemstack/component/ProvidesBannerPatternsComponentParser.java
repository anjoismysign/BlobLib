package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import org.bukkit.block.banner.PatternType;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:provides_banner_patterns}: banner patterns this item provides
 * in a loom (pattern id, list of ids, or {@code #tag}).
 * <pre>{@code
 * ProvidesBannerPatterns: "#minecraft:pattern_item/globe"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class ProvidesBannerPatternsComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable RegistryKeySet<PatternType> patterns = ParserSupport.getKeySet(RegistryKey.BANNER_PATTERN, section, "ProvidesBannerPatterns");
        if (patterns != null)
            builder.data(DataComponentTypes.PROVIDES_BANNER_PATTERNS, patterns);
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.PROVIDES_BANNER_PATTERNS);
        if (v != null)
            section.set("ProvidesBannerPatterns", WriterSupport.keySet(v));
    }
}

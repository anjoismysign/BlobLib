package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import org.bukkit.block.banner.PatternType;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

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
}

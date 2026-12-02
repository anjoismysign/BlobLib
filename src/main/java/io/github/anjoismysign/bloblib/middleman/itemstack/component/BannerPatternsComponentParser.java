package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BannerPatternLayers;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.DyeColor;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:banner_patterns}: pattern layers of a banner or shield, as
 * {@code "pattern color"} entries, bottom layer first.
 * <pre>{@code
 * BannerPatterns:
 *   - "minecraft:triangle_top red"
 *   - "minecraft:cross white"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class BannerPatternsComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.isList("BannerPatterns"))
            return;
        List<Pattern> patterns = new ArrayList<>();
        for (String entry : section.getStringList("BannerPatterns")) {
            String[] parts = entry.trim().split(" +");
            if (parts.length != 2)
                throw new ConfigurationFieldException("Invalid element inside 'BannerPatterns' (expected 'pattern color'): " + entry);
            PatternType pattern = ParserSupport.registryValue(RegistryKey.BANNER_PATTERN, parts[0], "BannerPatterns");
            patterns.add(new Pattern(ParserSupport.enumValue(DyeColor.class, parts[1], "BannerPatterns"), pattern));
        }
        builder.data(DataComponentTypes.BANNER_PATTERNS, BannerPatternLayers.bannerPatternLayers(patterns));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var layers = WriterSupport.data(itemStack, DataComponentTypes.BANNER_PATTERNS);
        if (layers == null || layers.patterns().isEmpty())
            return;
        section.set("BannerPatterns", layers.patterns().stream()
                .map(pattern -> WriterSupport.id(RegistryKey.BANNER_PATTERN, pattern.getPattern()) + " " + pattern.getColor().name())
                .toList());
    }
}

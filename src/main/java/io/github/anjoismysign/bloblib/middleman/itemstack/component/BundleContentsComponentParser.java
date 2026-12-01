package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BundleContents;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:bundle_contents}: the items stored inside a bundle.
 * Items are written as in {@link ParserSupport#getItems}: a list of material
 * names, or a section whose children are full item sections.
 * <pre>{@code
 * BundleContents:
 *   - DIAMOND
 *   - EMERALD
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class BundleContentsComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.contains("BundleContents"))
            return;
        builder.data(DataComponentTypes.BUNDLE_CONTENTS,
                BundleContents.bundleContents(ParserSupport.getItems(section, "BundleContents")));
    }
}

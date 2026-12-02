package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.BundleContents;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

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

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var bundle = WriterSupport.data(itemStack, DataComponentTypes.BUNDLE_CONTENTS);
        if (bundle != null)
            WriterSupport.items(section, "BundleContents", bundle.contents(), format);
    }
}

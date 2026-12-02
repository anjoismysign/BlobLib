package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.SulfurCubeContent;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:sulfur_cube_content}: the item stored inside a sulfur cube.
 * A material name or a full item section.
 * <pre>{@code
 * SulfurCubeContent: DIAMOND
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class SulfurCubeContentComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable ItemStack item = ParserSupport.getItem(section, "SulfurCubeContent");
        if (item != null)
            builder.data(DataComponentTypes.SULFUR_CUBE_CONTENT, SulfurCubeContent.sulfurCubeContent(item));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var content = WriterSupport.data(itemStack, DataComponentTypes.SULFUR_CUBE_CONTENT);
        if (content != null && !content.absorbedItem().isEmpty())
            WriterSupport.item(section, "SulfurCubeContent", content.absorbedItem(), format);
    }
}

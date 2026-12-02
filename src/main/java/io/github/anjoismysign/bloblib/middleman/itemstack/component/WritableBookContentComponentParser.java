package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.WritableBookContent;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import io.papermc.paper.text.Filtered;

/**
 * {@code minecraft:writable_book_content}: pages of a book and quill, as plain text.
 * <pre>{@code
 * WritableBookContent:
 *   Pages:
 *     - "First page"
 *     - "Second page"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class WritableBookContentComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection bookSection = section.getConfigurationSection("WritableBookContent");
        if (bookSection == null)
            return;
        builder.data(DataComponentTypes.WRITABLE_BOOK_CONTENT,
                WritableBookContent.writeableBookContent().addPages(bookSection.getStringList("Pages")).build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var book = WriterSupport.data(itemStack, DataComponentTypes.WRITABLE_BOOK_CONTENT);
        if (book == null)
            return;
        section.createSection("WritableBookContent").set("Pages", book.pages().stream().map(Filtered::raw).toList());
    }
}

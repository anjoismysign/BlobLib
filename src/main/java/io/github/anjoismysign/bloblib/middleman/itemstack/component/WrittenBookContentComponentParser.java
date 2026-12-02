package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.WrittenBookContent;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:written_book_content}: a signed book. {@code Title} (up to 32
 * characters) and {@code Author} are required. {@code Pages} are text,
 * MiniMessage when the item uses {@code minimessage}, legacy {@code &} codes
 * otherwise. {@code Generation} is 0 to 3 (default 0); {@code Resolved} defaults to false.
 * <pre>{@code
 * WrittenBookContent:
 *   Title: "Field Notes"
 *   Author: "Ranger"
 *   Generation: 0
 *   Pages:
 *     - "&lDay 1&r\nThe forest is quiet."
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class WrittenBookContentComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection bookSection = section.getConfigurationSection("WrittenBookContent");
        if (bookSection == null)
            return;
        @Nullable String title = bookSection.getString("Title");
        @Nullable String author = bookSection.getString("Author");
        if (title == null || author == null)
            throw new ConfigurationFieldException("'WrittenBookContent' needs both 'Title' and 'Author'");
        boolean miniMessage = ParserSupport.isMiniMessage(section);
        WrittenBookContent.Builder book = WrittenBookContent.writtenBookContent(title, author);
        ParserSupport.readInt(bookSection, "Generation", book::generation);
        ParserSupport.readBoolean(bookSection, "Resolved", book::resolved);
        for (String page : bookSection.getStringList("Pages")) {
            book.addPage(ParserSupport.text(page, miniMessage));
        }
        builder.data(DataComponentTypes.WRITTEN_BOOK_CONTENT, book.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var book = WriterSupport.data(itemStack, DataComponentTypes.WRITTEN_BOOK_CONTENT);
        if (book == null)
            return;
        ConfigurationSection bookSection = section.createSection("WrittenBookContent");
        bookSection.set("Title", book.title().raw());
        bookSection.set("Author", book.author());
        bookSection.set("Generation", book.generation());
        bookSection.set("Resolved", book.resolved());
        bookSection.set("Pages", book.pages().stream().map(page -> WriterSupport.text(section, format, page.raw())).toList());
    }
}

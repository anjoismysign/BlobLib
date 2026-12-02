package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Reads one item data component (or one closely related group of YAML keys)
 * from an {@code ItemStack} configuration section and applies it to the
 * {@link ItemStackBuilder} being built.
 * <p>
 * Implementations must do nothing when their keys are absent, so that every
 * registered parser can run on every item section.
 *
 * @see ComponentParserRegistry
 */
@FunctionalInterface
public interface ComponentParser {

    /**
     * Reads the component from {@code section} and applies it to {@code builder}.
     *
     * @param section the {@code ItemStack} section of the item definition
     * @param builder the builder of the item being built
     */
    void parse(@NotNull ConfigurationSection section,
               @NotNull ItemStackBuilder builder);

    /**
     * Writes the component of {@code itemStack} into {@code section}, in the
     * format {@link #parse} reads back. It is the inverse of {@link #parse},
     * used by {@link io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackWriter}.
     * <p>
     * Implementations must do nothing when {@code itemStack} keeps the default
     * value of the component for its item type (see {@link WriterSupport#data}),
     * so that defaults are not copied into the written section.
     * Text is written through {@link WriterSupport#text}, and nested items through
     * {@link WriterSupport#item}, so both follow {@code format}.
     * The default implementation writes nothing.
     *
     * @param itemStack the item being written
     * @param section   the {@code ItemStack} section being written
     * @param format    how text is written
     */
    default void write(@NotNull ItemStack itemStack,
                       @NotNull ConfigurationSection section,
                       @NotNull TextFormat format) {
    }
}

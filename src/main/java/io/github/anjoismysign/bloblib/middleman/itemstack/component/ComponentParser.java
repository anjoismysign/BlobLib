package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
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
}

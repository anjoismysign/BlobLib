package io.github.anjoismysign.bloblib.middleman.itemstack;

import io.github.anjoismysign.bloblib.utility.TextColor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;

/**
 * How {@link ItemStackWriter} writes text (display name, item name, lore, and the
 * text inside components such as book pages, sign lines or attribute displays).
 */
public enum TextFormat {
    /**
     * MiniMessage, with {@code minimessage: true} on the item section.
     * Lossless: fonts, gradients, hover and click events are kept.
     */
    MINI_MESSAGE,
    /**
     * Legacy {@code &} color codes, with hex colors as {@code &#RRGGBB}, the way
     * {@link TextColor#PARSE} reads an item section without {@code minimessage}.
     * Only colors and decorations are kept: anything legacy codes cannot express
     * (fonts, gradients beyond per-character colors, hover and click events,
     * translatable or keybind text) is flattened or lost.
     */
    LEGACY;

    private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.builder()
            .character('&')
            .hexCharacter('#')
            .hexColors()
            .build();

    /**
     * @return whether the item section must be marked {@code minimessage: true}
     */
    public boolean isMiniMessage() {
        return this == MINI_MESSAGE;
    }

    /**
     * Serializes a text component in this format.
     *
     * @param component The text
     * @return The serialized text
     */
    @NotNull
    public String serialize(@NotNull Component component) {
        return switch (this) {
            case MINI_MESSAGE -> MiniMessage.miniMessage().serialize(component);
            case LEGACY -> LEGACY_SERIALIZER.serialize(component);
        };
    }
}

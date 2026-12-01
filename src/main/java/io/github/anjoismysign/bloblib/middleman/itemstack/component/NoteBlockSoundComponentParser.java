package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:note_block_sound}: sound a note block plays when this player
 * head is placed on it.
 * <pre>{@code
 * NoteBlockSound: "minecraft:entity.item.pickup"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class NoteBlockSoundComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ParserSupport.readKey(section, "NoteBlockSound", key -> builder.data(DataComponentTypes.NOTE_BLOCK_SOUND, key));
    }
}

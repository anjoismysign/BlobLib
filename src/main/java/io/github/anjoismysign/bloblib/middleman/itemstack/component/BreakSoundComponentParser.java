package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:break_sound}: sound event played when the item breaks.
 * <pre>{@code
 * BreakSound: "minecraft:item.wolf_armor.break"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class BreakSoundComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ParserSupport.readKey(section, "BreakSound", key -> builder.data(DataComponentTypes.BREAK_SOUND, key));
    }
}

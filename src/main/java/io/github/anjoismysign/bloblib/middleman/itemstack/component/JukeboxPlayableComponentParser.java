package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.JukeboxPlayable;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:jukebox_playable}: jukebox song played when inserted, by id.
 * <pre>{@code
 * JukeboxPlayable: "minecraft:pigstep"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class JukeboxPlayableComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable String song = section.getString("JukeboxPlayable");
        if (song != null)
            builder.data(DataComponentTypes.JUKEBOX_PLAYABLE,
                    JukeboxPlayable.jukeboxPlayable(ParserSupport.registryValue(RegistryKey.JUKEBOX_SONG, song, "JukeboxPlayable")).build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.JUKEBOX_PLAYABLE);
        if (v != null)
            section.set("JukeboxPlayable", WriterSupport.id(RegistryKey.JUKEBOX_SONG, v.jukeboxSong()));
    }
}

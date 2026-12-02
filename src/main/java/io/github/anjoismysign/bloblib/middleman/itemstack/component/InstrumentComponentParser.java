package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:instrument}: goat horn instrument, by registry id.
 * Inline instrument definitions are not supported.
 * <pre>{@code
 * Instrument: "minecraft:feel_goat_horn"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class InstrumentComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable String instrument = section.getString("Instrument");
        if (instrument != null)
            builder.data(DataComponentTypes.INSTRUMENT, ParserSupport.registryValue(RegistryKey.INSTRUMENT, instrument, "Instrument"));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.INSTRUMENT);
        if (v != null)
            section.set("Instrument", WriterSupport.id(RegistryKey.INSTRUMENT, v));
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * Fire resistance, stored as {@code minecraft:damage_resistant} with {@code #minecraft:is_fire}.
 * <pre>{@code
 * FireResistant: true
 * }</pre>
 */
public final class FireResistantComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isBoolean("FireResistant"))
            builder.fireResistant(section.getBoolean("FireResistant"));
    }
}

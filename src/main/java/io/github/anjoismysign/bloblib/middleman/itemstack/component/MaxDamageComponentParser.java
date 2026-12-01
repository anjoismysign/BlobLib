package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:max_damage}: total durability.
 * <pre>{@code
 * MaxDamage: 250
 * }</pre>
 */
public final class MaxDamageComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.isInt("MaxDamage"))
            return;
        int maxDamage = section.getInt("MaxDamage");
        if (maxDamage < 0)
            throw new ConfigurationFieldException("'MaxDamage' field is not a valid max damage value");
        builder.maxDamage(maxDamage);
    }
}

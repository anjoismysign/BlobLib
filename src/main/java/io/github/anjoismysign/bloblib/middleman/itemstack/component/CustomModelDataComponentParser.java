package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:custom_model_data}, legacy single integer form.
 * <pre>{@code
 * CustomModelData: 1001
 * }</pre>
 */
public final class CustomModelDataComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isInt("CustomModelData"))
            builder.customModelData(section.getInt("CustomModelData"));
    }
}

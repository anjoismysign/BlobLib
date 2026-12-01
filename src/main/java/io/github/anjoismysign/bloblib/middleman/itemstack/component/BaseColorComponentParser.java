package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.DyeColor;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:base_color}: base dye color of the banner on a shield.
 * <pre>{@code
 * BaseColor: LIME
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class BaseColorComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable String color = section.getString("BaseColor");
        if (color != null)
            builder.data(DataComponentTypes.BASE_COLOR, ParserSupport.enumValue(DyeColor.class, color, "BaseColor"));
    }
}

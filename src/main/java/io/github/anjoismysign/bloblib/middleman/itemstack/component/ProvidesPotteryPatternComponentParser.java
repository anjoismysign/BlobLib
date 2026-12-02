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
 * {@code minecraft:provides_pottery_pattern}: decorated pot pattern this item
 * provides on a pot side, by registry id.
 * <pre>{@code
 * ProvidesPotteryPattern: "minecraft:skull"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class ProvidesPotteryPatternComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable String pattern = section.getString("ProvidesPotteryPattern");
        if (pattern != null)
            builder.data(DataComponentTypes.PROVIDES_POTTERY_PATTERN,
                    ParserSupport.registryValue(RegistryKey.DECORATED_POT_PATTERN, pattern, "ProvidesPotteryPattern"));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.PROVIDES_POTTERY_PATTERN);
        if (v != null)
            section.set("ProvidesPotteryPattern", WriterSupport.id(RegistryKey.DECORATED_POT_PATTERN, v));
    }
}

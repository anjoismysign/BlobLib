package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseRemainder;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:use_remainder}: item left behind when the stack shrinks after
 * use. A material name or a full item section.
 * <pre>{@code
 * UseRemainder: BOWL
 *
 * UseRemainder:
 *   Material: BONE
 *   Amount: 2
 *   DisplayName: "&fChicken Bone"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class UseRemainderComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable ItemStack remainder = ParserSupport.getItem(section, "UseRemainder");
        if (remainder != null)
            builder.data(DataComponentTypes.USE_REMAINDER, UseRemainder.useRemainder(remainder));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var remainder = WriterSupport.data(itemStack, DataComponentTypes.USE_REMAINDER);
        if (remainder != null && !remainder.transformInto().isEmpty())
            WriterSupport.item(section, "UseRemainder", remainder.transformInto(), format);
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ChargedProjectiles;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:charged_projectiles}: projectiles loaded into a crossbow.
 * Items are written as in {@link ParserSupport#getItems}: a list of material
 * names, or a section whose children are full item sections.
 * <pre>{@code
 * ChargedProjectiles:
 *   Arrow:
 *     Material: SPECTRAL_ARROW
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class ChargedProjectilesComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.contains("ChargedProjectiles"))
            return;
        builder.data(DataComponentTypes.CHARGED_PROJECTILES,
                ChargedProjectiles.chargedProjectiles(ParserSupport.getItems(section, "ChargedProjectiles")));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var projectiles = WriterSupport.data(itemStack, DataComponentTypes.CHARGED_PROJECTILES);
        if (projectiles != null)
            WriterSupport.items(section, "ChargedProjectiles", projectiles.projectiles(), format);
    }
}

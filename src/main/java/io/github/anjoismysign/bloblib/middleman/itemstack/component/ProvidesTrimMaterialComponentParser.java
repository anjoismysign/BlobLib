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
 * {@code minecraft:provides_trim_material}: trim material this item provides in
 * a smithing table, by registry id.
 * <pre>{@code
 * ProvidesTrimMaterial: "minecraft:amethyst"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class ProvidesTrimMaterialComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable String material = section.getString("ProvidesTrimMaterial");
        if (material != null)
            builder.data(DataComponentTypes.PROVIDES_TRIM_MATERIAL,
                    ParserSupport.registryValue(RegistryKey.TRIM_MATERIAL, material, "ProvidesTrimMaterial"));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.PROVIDES_TRIM_MATERIAL);
        if (v != null)
            section.set("ProvidesTrimMaterial", WriterSupport.id(RegistryKey.TRIM_MATERIAL, v));
    }
}

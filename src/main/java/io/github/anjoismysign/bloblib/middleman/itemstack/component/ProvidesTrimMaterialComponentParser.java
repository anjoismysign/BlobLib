package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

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
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:damage_type}: the damage type this item deals.
 * <pre>{@code
 * DamageType: "minecraft:campfire"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class DamageTypeComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable String damageType = section.getString("DamageType");
        if (damageType != null)
            builder.data(DataComponentTypes.DAMAGE_TYPE, ParserSupport.registryValue(RegistryKey.DAMAGE_TYPE, damageType, "DamageType"));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.DAMAGE_TYPE);
        if (v != null)
            section.set("DamageType", WriterSupport.id(RegistryKey.DAMAGE_TYPE, v));
    }
}

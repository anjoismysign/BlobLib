package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DamageResistant;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:damage_resistant}: the item is immune to a damage type tag
 * while dropped or equipped. Overrides {@code FireResistant} when both are set.
 * <pre>{@code
 * DamageResistant: "#minecraft:is_explosion"
 *
 * DamageResistant:
 *   Types: "#minecraft:is_fire"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class DamageResistantComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        @Nullable String types = section.isConfigurationSection("DamageResistant")
                ? section.getConfigurationSection("DamageResistant").getString("Types")
                : section.getString("DamageResistant");
        if (types == null)
            return;
        builder.data(DataComponentTypes.DAMAGE_RESISTANT,
                DamageResistant.damageResistant(ParserSupport.tag(RegistryKey.DAMAGE_TYPE, types, "DamageResistant")));
    }
}

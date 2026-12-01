package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:trim}: armor trim pattern and material.
 * <pre>{@code
 * ArmorTrim:
 *   TrimMaterial: "minecraft:emerald"
 *   TrimPattern: "minecraft:host"
 * }</pre>
 */
@SuppressWarnings("PatternValidation")
public final class ArmorTrimComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection armorTrim = section.getConfigurationSection("ArmorTrim");
        if (armorTrim == null)
            return;
        if (!armorTrim.isString("TrimMaterial"))
            throw new ConfigurationFieldException("ArmorTrim is missing 'TrimMaterial' field");
        String trimMaterial = armorTrim.getString("TrimMaterial");
        if (!armorTrim.isString("TrimPattern"))
            throw new ConfigurationFieldException("ArmorTrim is missing 'TrimPattern' field");
        String trimPattern = armorTrim.getString("TrimPattern");
        RegistryAccess registryAccess = RegistryAccess.registryAccess();
        TrimMaterial material = registryAccess.getRegistry(RegistryKey.TRIM_MATERIAL).get(Key.key(trimMaterial));
        if (material == null)
            throw new ConfigurationFieldException("'" + trimMaterial + "' is not a valid TrimMaterial");
        TrimPattern pattern = registryAccess.getRegistry(RegistryKey.TRIM_PATTERN).get(Key.key(trimPattern));
        if (pattern == null)
            throw new ConfigurationFieldException("'" + trimPattern + "' is not a valid TrimPattern");
        builder.armorTrim(new ArmorTrim(material, pattern));
    }
}

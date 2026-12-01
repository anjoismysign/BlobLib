package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.tag.Tag;
import io.papermc.paper.registry.tag.TagKey;
import net.kyori.adventure.key.Key;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.EquipmentSlot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:equippable}: lets the item be equipped in a slot.
 * <pre>{@code
 * Equippable:
 *   EquipmentSlot: HEAD
 *   EquipSound: "minecraft:item.armor.equip_generic"
 *   AssetId: "mypack:crown"
 *   CameraOverlay: "mypack:misc/crown_overlay"
 *   Dispensable: true
 *   Swappable: true
 *   DamageOnHurt: false
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class EquippableComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection equippableSection = section.getConfigurationSection("Equippable");
        if (equippableSection == null)
            return;
        String path = "Equippable";
        @Nullable String equipmentSlot = equippableSection.getString("EquipmentSlot");
        if (equipmentSlot == null)
            throw new ConfigurationFieldException("'" + path + ".EquipmentSlot' field is not valid");
        EquipmentSlot slot;
        try {
            slot = EquipmentSlot.valueOf(equipmentSlot);
        } catch (IllegalArgumentException exception) {
            throw new ConfigurationFieldException("'" + path + ".EquipmentSlot' field is not valid");
        }
        var equippable = Equippable.equippable(slot);
        @Nullable String cameraOverlay = equippableSection.getString("CameraOverlay");
        if (cameraOverlay != null)
            equippable.cameraOverlay(splitKey(path + ".CameraOverlay", cameraOverlay));
        @Nullable String equipSound = equippableSection.getString("EquipSound");
        if (equipSound != null)
            equippable.equipSound(splitKey(path + ".EquipSound", equipSound));
        @Nullable String assetId = equippableSection.getString("AssetId");
        if (assetId != null)
            equippable.assetId(splitKey(path + ".AssetId", assetId));
        @Nullable String allowedEntities = section.getString("AllowedEntities");
        if (allowedEntities != null) {
            RegistryKey<EntityType> registryKey = RegistryKey.ENTITY_TYPE;
            TagKey<EntityType> tagKey = registryKey.tagKey(allowedEntities);
            Registry<EntityType> registry = RegistryAccess.registryAccess().getRegistry(registryKey);
            if (!registry.hasTag(tagKey))
                throw new ConfigurationFieldException("'" + path + ".AllowedEntities' is not valid: " + allowedEntities);
            Tag<EntityType> tag = registry.getTag(tagKey);
            equippable.allowedEntities(tag);
        }
        equippable.damageOnHurt(equippableSection.getBoolean("DamageOnHurt", false));
        equippable.dispensable(equippableSection.getBoolean("Dispensable", false));
        equippable.swappable(equippableSection.getBoolean("Swappable", false));
        builder.equippable(equippable.build());
    }

    private static Key splitKey(String path, String value) {
        String[] split = value.split(":");
        if (split.length != 2)
            throw new ConfigurationFieldException("'" + path + "' field is not valid: " + value);
        return Key.key(split[0], split[1]);
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import io.papermc.paper.registry.tag.TagKey;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * {@code minecraft:equippable}: lets the item be equipped in a slot.
 * <ul>
 *     <li>{@code EquipmentSlot} (required): HEAD, CHEST, LEGS, FEET, BODY,
 *     HAND, OFF_HAND or SADDLE. Vanilla names (head, mainhand, offhand...) also work.</li>
 *     <li>{@code EquipSound}, {@code ShearingSound}: sound event ids.</li>
 *     <li>{@code AssetId}: equipment model id ({@code assets/<ns>/equipment/<id>.json}).
 *     When omitted, an asset the item's provider set (such as a LibreArmors piece's
 *     3D armor, {@code Material: LA-<piece id>}) is kept.</li>
 *     <li>{@code CameraOverlay}: overlay texture id.</li>
 *     <li>{@code AllowedEntities}: an entity id, a list of entity ids, or an entity
 *     tag ({@code "#minecraft:skeletons"}; a bare tag name still works).</li>
 *     <li>{@code Dispensable}, {@code Swappable}, {@code DamageOnHurt}: default to
 *     {@code false} when omitted (unlike vanilla, which defaults them to true).</li>
 *     <li>{@code EquipOnInteract}, {@code CanBeSheared}: default to {@code false}.</li>
 * </ul>
 * <pre>{@code
 * Equippable:
 *   EquipmentSlot: HEAD
 *   EquipSound: "minecraft:item.armor.equip_generic"
 *   AssetId: "mypack:crown"
 *   CameraOverlay: "mypack:misc/crown_overlay"
 *   AllowedEntities: "#minecraft:skeletons"
 *   Dispensable: true
 *   Swappable: true
 *   DamageOnHurt: false
 *   EquipOnInteract: true
 *   CanBeSheared: true
 *   ShearingSound: "minecraft:item.shears.snip"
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
        var equippable = Equippable.equippable(slot(equipmentSlot, path + ".EquipmentSlot"));
        @Nullable Key cameraOverlay = ParserSupport.getKey(equippableSection, "CameraOverlay");
        if (cameraOverlay != null)
            equippable.cameraOverlay(cameraOverlay);
        @Nullable Key equipSound = ParserSupport.getKey(equippableSection, "EquipSound");
        if (equipSound != null)
            equippable.equipSound(equipSound);
        @Nullable Key assetId = ParserSupport.getKey(equippableSection, "AssetId");
        if (assetId == null)
            assetId = providedAsset(builder);
        if (assetId != null)
            equippable.assetId(assetId);
        @Nullable RegistryKeySet<EntityType> allowedEntities = allowedEntities(equippableSection);
        // Older files declared AllowedEntities next to Equippable rather than inside it
        if (allowedEntities == null)
            allowedEntities = allowedEntities(section);
        if (allowedEntities != null)
            equippable.allowedEntities(allowedEntities);
        equippable.damageOnHurt(equippableSection.getBoolean("DamageOnHurt", false));
        equippable.dispensable(equippableSection.getBoolean("Dispensable", false));
        equippable.swappable(equippableSection.getBoolean("Swappable", false));
        equippable.equipOnInteract(equippableSection.getBoolean("EquipOnInteract", false));
        equippable.canBeSheared(equippableSection.getBoolean("CanBeSheared", false));
        @Nullable Key shearingSound = ParserSupport.getKey(equippableSection, "ShearingSound");
        if (shearingSound != null)
            equippable.shearSound(shearingSound);
        builder.equippable(equippable.build());
    }

    /**
     * @return The asset an item provider (LibreArmors, ItemsAdder...) gave the item, or null
     * if it has none or it is just the one of its material.
     */
    @Nullable
    private static Key providedAsset(@NotNull ItemStackBuilder builder) {
        if (!builder.isDataOverridden(DataComponentTypes.EQUIPPABLE))
            return null;
        @Nullable Equippable provided = builder.getData(DataComponentTypes.EQUIPPABLE);
        return provided == null ? null : provided.assetId();
    }

    @Nullable
    private static RegistryKeySet<EntityType> allowedEntities(@NotNull ConfigurationSection section) {
        if (section.isList("AllowedEntities"))
            return ParserSupport.getKeySet(RegistryKey.ENTITY_TYPE, section, "AllowedEntities");
        @Nullable String value = section.getString("AllowedEntities");
        if (value == null)
            return null;
        String path = "Equippable.AllowedEntities";
        if (value.startsWith("#"))
            return ParserSupport.tag(RegistryKey.ENTITY_TYPE, value, path);
        // A bare value was historically a tag name; keep that, else treat it as an entity id
        TagKey<EntityType> tagKey = TagKey.create(RegistryKey.ENTITY_TYPE, ParserSupport.key(value, path));
        if (RegistryAccess.registryAccess().getRegistry(RegistryKey.ENTITY_TYPE).hasTag(tagKey))
            return ParserSupport.tag(RegistryKey.ENTITY_TYPE, value, path);
        return ParserSupport.keySet(RegistryKey.ENTITY_TYPE, value, path);
    }

    /**
     * Reads an equipment slot, written as a Bukkit name ({@code OFF_HAND})
     * or a vanilla name ({@code offhand}).
     */
    @NotNull
    static EquipmentSlot slot(@NotNull String value,
                              @NotNull String path) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "mainhand" -> EquipmentSlot.HAND;
            case "offhand" -> EquipmentSlot.OFF_HAND;
            default -> ParserSupport.enumValue(EquipmentSlot.class, value, path);
        };
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var equippable = WriterSupport.data(itemStack, DataComponentTypes.EQUIPPABLE);
        if (equippable == null)
            return;
        ConfigurationSection equippableSection = section.createSection("Equippable");
        equippableSection.set("EquipmentSlot", equippable.slot().name());
        WriterSupport.setKey(equippableSection, "EquipSound", equippable.equipSound());
        WriterSupport.setKey(equippableSection, "AssetId", equippable.assetId());
        WriterSupport.setKey(equippableSection, "CameraOverlay", equippable.cameraOverlay());
        if (equippable.allowedEntities() != null)
            equippableSection.set("AllowedEntities", WriterSupport.keySet(equippable.allowedEntities()));
        equippableSection.set("Dispensable", equippable.dispensable());
        equippableSection.set("Swappable", equippable.swappable());
        equippableSection.set("DamageOnHurt", equippable.damageOnHurt());
        equippableSection.set("EquipOnInteract", equippable.equipOnInteract());
        equippableSection.set("CanBeSheared", equippable.canBeSheared());
        WriterSupport.setKey(equippableSection, "ShearingSound", equippable.shearSound());
    }
}

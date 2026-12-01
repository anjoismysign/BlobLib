package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.UUID;

/**
 * {@code minecraft:attribute_modifiers}. Each key is an attribute id.
 * <pre>{@code
 * Attributes:
 *   attack_damage:
 *     Amount: 7.0
 *     Operation: ADD_NUMBER
 *     EquipmentSlotGroup: mainhand
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class AttributesComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection attributes = section.getConfigurationSection("Attributes");
        if (attributes == null)
            return;
        ItemAttributeModifiers.Builder attributesBuilder = ItemAttributeModifiers.itemAttributes();
        for (String key : attributes.getKeys(false)) {
            String attributeKey = key.toLowerCase(Locale.ROOT);
            if (!attributes.isConfigurationSection(key))
                throw new ConfigurationFieldException("Attribute '" + key + "' is not valid");
            ConfigurationSection attributeSection = attributes.getConfigurationSection(key);
            try {
                Attribute attribute = RegistryAccess.registryAccess().getRegistry(RegistryKey.ATTRIBUTE).get(Key.key(attributeKey));
                if (attribute == null)
                    throw new ConfigurationFieldException("No Attribute found by: " + attributeKey);
                if (!attributeSection.isDouble("Amount"))
                    throw new ConfigurationFieldException("Attribute '" + key + "' has an invalid amount (DECIMAL NUMBER)");
                String name = attributes.getString("Name", UUID.randomUUID().toString());
                double amount = attributeSection.getDouble("Amount");
                if (!attributeSection.isString("Operation"))
                    throw new ConfigurationFieldException("Attribute '" + key + "' is missing 'Operation' field");
                EquipmentSlotGroup equipmentSlot;
                String readEquipmentSlotGroup = attributeSection.getString("EquipmentSlotGroup");
                if (readEquipmentSlotGroup != null) {
                    try {
                        equipmentSlot = EquipmentSlotGroup.getByName(readEquipmentSlotGroup);
                    } catch (IllegalArgumentException exception) {
                        throw new ConfigurationFieldException("EquipmentSlot '" + readEquipmentSlotGroup + "' is not valid");
                    }
                } else {
                    equipmentSlot = null;
                }
                if (equipmentSlot == null)
                    throw new ConfigurationFieldException("EquipmentSlot not set for 'Attributes' section");
                AttributeModifier.Operation operation = AttributeModifier.Operation.valueOf(attributeSection.getString("Operation"));
                NamespacedKey namespacedKey = new NamespacedKey(BlobLib.getInstance(), name);
                attributesBuilder.addModifier(attribute, new AttributeModifier(namespacedKey, amount, operation, equipmentSlot));
            } catch (IllegalArgumentException exception) {
                throw new ConfigurationFieldException("Attribute '" + key + "' has an invalid Operation");
            }
        }
        builder.attributeModifiers(attributesBuilder.build());
    }
}

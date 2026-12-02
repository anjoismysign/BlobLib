package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.attribute.AttributeModifierDisplay;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * {@code minecraft:attribute_modifiers}. Each child is one modifier, keyed by
 * its attribute id unless it sets {@code Type}.
 * <ul>
 *     <li>{@code Type}: attribute id. Lets several modifiers target one attribute.
 *     Defaults to the child key.</li>
 *     <li>{@code Amount} (required): number used by the operation.</li>
 *     <li>{@code Operation} (required): ADD_NUMBER / add_value, ADD_SCALAR /
 *     add_multiplied_base, or MULTIPLY_SCALAR_1 / add_multiplied_total.</li>
 *     <li>{@code EquipmentSlotGroup}: any, hand, armor, mainhand, offhand, head,
 *     chest, legs, feet, body or saddle. Defaults to any.</li>
 *     <li>{@code Id}: namespaced modifier id. {@code Name} sets an id in the BlobLib
 *     namespace instead, or in its own namespace if it has one ({@code "mypack:speed"}). A random id is used when both are omitted.</li>
 *     <li>{@code Display}: DEFAULT, HIDDEN, or a section with {@code Type: OVERRIDE}
 *     and {@code Value} (text, MiniMessage when the item uses {@code minimessage}).</li>
 * </ul>
 * <pre>{@code
 * Attributes:
 *   attack_damage:
 *     Amount: 7.0
 *     Operation: ADD_NUMBER
 *     EquipmentSlotGroup: mainhand
 *     Id: "mypack:ruby_sword_damage"
 *   Speed:
 *     Type: "minecraft:movement_speed"
 *     Amount: 0.1
 *     Operation: add_multiplied_base
 *     EquipmentSlotGroup: mainhand
 *     Display:
 *       Type: OVERRIDE
 *       Value: "&9+10% Speed"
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
        boolean miniMessage = ParserSupport.isMiniMessage(section);
        ItemAttributeModifiers.Builder attributesBuilder = ItemAttributeModifiers.itemAttributes();
        for (String key : attributes.getKeys(false)) {
            if (!attributes.isConfigurationSection(key))
                throw new ConfigurationFieldException("Attribute '" + key + "' is not valid");
            ConfigurationSection attributeSection = attributes.getConfigurationSection(key);
            String path = "Attributes." + key;
            String attributeKey = attributeSection.getString("Type", key).toLowerCase(Locale.ROOT);
            Attribute attribute = ParserSupport.registryValue(RegistryKey.ATTRIBUTE, attributeKey, path);
            if (!ParserSupport.isNumber(attributeSection, "Amount"))
                throw new ConfigurationFieldException("Attribute '" + key + "' has an invalid amount (DECIMAL NUMBER)");
            double amount = attributeSection.getDouble("Amount");
            @Nullable String readOperation = attributeSection.getString("Operation");
            if (readOperation == null)
                throw new ConfigurationFieldException("Attribute '" + key + "' is missing 'Operation' field");
            AttributeModifier.Operation operation = operation(readOperation, path);
            EquipmentSlotGroup equipmentSlot = slotGroup(attributeSection.getString("EquipmentSlotGroup", "any"));
            AttributeModifier modifier = new AttributeModifier(id(attributeSection, path), amount, operation, equipmentSlot);
            attributesBuilder.addModifier(attribute, modifier, equipmentSlot, display(attributeSection, path, miniMessage));
        }
        builder.attributeModifiers(attributesBuilder.build());
    }

    @NotNull
    private static NamespacedKey id(@NotNull ConfigurationSection attributeSection,
                                    @NotNull String path) {
        @Nullable Key id = ParserSupport.getKey(attributeSection, "Id");
        if (id != null)
            return new NamespacedKey(id.namespace(), id.value());
        @Nullable String name = attributeSection.getString("Name");
        if (name == null)
            return new NamespacedKey(BlobLib.getInstance(), UUID.randomUUID().toString());
        String namePath = path + ".Name";
        if (name.indexOf(':') >= 0) {
            Key key = ParserSupport.key(name, namePath);
            return new NamespacedKey(key.namespace(), key.value());
        }
        @Nullable NamespacedKey key = NamespacedKey.fromString(name.toLowerCase(Locale.ROOT), BlobLib.getInstance());
        if (key == null)
            throw new ConfigurationFieldException("'" + namePath + "' is not a valid key: " + name);
        return key;
    }

    @NotNull
    private static EquipmentSlotGroup slotGroup(@NotNull String name) {
        @Nullable EquipmentSlotGroup group = EquipmentSlotGroup.getByName(name.toLowerCase(Locale.ROOT));
        if (group == null)
            throw new ConfigurationFieldException("EquipmentSlot '" + name + "' is not valid");
        return group;
    }

    @NotNull
    private static AttributeModifier.Operation operation(@NotNull String value,
                                                         @NotNull String path) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "add_value" -> AttributeModifier.Operation.ADD_NUMBER;
            case "add_multiplied_base" -> AttributeModifier.Operation.ADD_SCALAR;
            case "add_multiplied_total" -> AttributeModifier.Operation.MULTIPLY_SCALAR_1;
            default -> {
                try {
                    yield AttributeModifier.Operation.valueOf(value);
                } catch (IllegalArgumentException exception) {
                    throw new ConfigurationFieldException("Attribute '" + path + "' has an invalid Operation");
                }
            }
        };
    }

    @NotNull
    private static AttributeModifierDisplay display(@NotNull ConfigurationSection attributeSection,
                                                    @NotNull String path,
                                                    boolean miniMessage) {
        ConfigurationSection displaySection = attributeSection.getConfigurationSection("Display");
        String type;
        if (displaySection != null)
            type = displaySection.getString("Type", "default");
        else
            type = attributeSection.getString("Display", "default");
        return switch (type.toLowerCase(Locale.ROOT)) {
            case "default" -> AttributeModifierDisplay.reset();
            case "hidden" -> AttributeModifierDisplay.hidden();
            case "override" -> {
                @Nullable String value = displaySection == null ? null : displaySection.getString("Value");
                if (value == null)
                    throw new ConfigurationFieldException("'" + path + ".Display' of type OVERRIDE needs 'Value'");
                yield AttributeModifierDisplay.override(ParserSupport.text(value, miniMessage));
            }
            default -> throw new ConfigurationFieldException("'" + path + ".Display' is not DEFAULT, HIDDEN or OVERRIDE: " + type);
        };
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var modifiers = WriterSupport.data(itemStack, DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (modifiers == null || modifiers.modifiers().isEmpty())
            return;
        ConfigurationSection attributes = section.createSection("Attributes");
        int index = 1;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            ConfigurationSection attributeSection = attributes.createSection(String.valueOf(index++));
            AttributeModifier modifier = entry.modifier();
            attributeSection.set("Type", WriterSupport.id(RegistryKey.ATTRIBUTE, entry.attribute()));
            attributeSection.set("Amount", modifier.getAmount());
            attributeSection.set("Operation", modifier.getOperation().name());
            attributeSection.set("EquipmentSlotGroup", entry.getGroup().toString());
            attributeSection.set("Id", modifier.getKey().asString());
            switch (entry.display()) {
                case AttributeModifierDisplay.Hidden ignored -> attributeSection.set("Display", "HIDDEN");
                case AttributeModifierDisplay.OverrideText override -> {
                    ConfigurationSection displaySection = attributeSection.createSection("Display");
                    displaySection.set("Type", "OVERRIDE");
                    displaySection.set("Value", WriterSupport.text(section, format, override.text()));
                }
                default -> {
                }
            }
        }
    }
}

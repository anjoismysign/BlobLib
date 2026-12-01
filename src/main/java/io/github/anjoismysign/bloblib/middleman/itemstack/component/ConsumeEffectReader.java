package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.papermc.paper.datacomponent.item.consumable.ConsumeEffect;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.set.RegistrySet;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads consume effects, shared by the components that carry them.
 * <p>
 * Each child of the effects section is one effect, with a {@code Type} of
 * {@code APPLY_STATUS_EFFECTS}, {@code REMOVE_STATUS_EFFECTS},
 * {@code CLEAR_ALL_STATUS_EFFECTS}, {@code PLAY_SOUND} or {@code TELEPORT_RANDOMLY}.
 * Potion effects are written as
 * {@code "namespace:effect duration amplifier [ambient] [particles] [icon]"}.
 * <pre>{@code
 * ConsumeEffects:
 *   Regen:
 *     Type: APPLY_STATUS_EFFECTS
 *     Probability: 1.0
 *     Effects:
 *       - "minecraft:regeneration 100 1"
 *   Cleanse:
 *     Type: REMOVE_STATUS_EFFECTS
 *     Effects:
 *       - "minecraft:poison"
 *   Burp:
 *     Type: PLAY_SOUND
 *     Sound: "minecraft:entity.player.burp"
 *   Blink:
 *     Type: TELEPORT_RANDOMLY
 *     Diameter: 16.0
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class ConsumeEffectReader {

    private ConsumeEffectReader() {
    }

    /**
     * Reads every consume effect declared under {@code effectsSection}.
     *
     * @param effectsSection the section whose children are effects
     * @return the effects, in declaration order
     */
    @NotNull
    public static List<ConsumeEffect> read(@NotNull ConfigurationSection effectsSection) {
        List<ConsumeEffect> effects = new ArrayList<>();
        for (String effectName : effectsSection.getKeys(false)) {
            ConfigurationSection effectSection = effectsSection.getConfigurationSection(effectName);
            if (effectSection == null)
                continue;
            effects.add(read(effectName, effectSection));
        }
        return effects;
    }

    @NotNull
    private static ConsumeEffect read(@NotNull String effectName,
                                      @NotNull ConfigurationSection effectSection) {
        String effectType = effectSection.getString("Type");
        if (effectType == null)
            throw new ConfigurationFieldException("ConsumeEffect '" + effectName + "' is missing 'Type' field");
        switch (effectType.toUpperCase()) {
            case "APPLY_STATUS_EFFECTS": {
                List<PotionEffect> potionEffects = new ArrayList<>();
                float probability = (float) effectSection.getDouble("Probability", 1.0);
                if (effectSection.isList("Effects")) {
                    for (String effectString : effectSection.getStringList("Effects")) {
                        potionEffects.add(potionEffect(effectString));
                    }
                }
                return ConsumeEffect.applyStatusEffects(potionEffects, probability);
            }
            case "REMOVE_STATUS_EFFECTS": {
                List<TypedKey<PotionEffectType>> list = new ArrayList<>();
                for (String effectNameStr : effectSection.getStringList("Effects")) {
                    list.add(TypedKey.create(RegistryKey.MOB_EFFECT, Key.key(effectNameStr)));
                }
                return ConsumeEffect.removeEffects(RegistrySet.keySet(RegistryKey.MOB_EFFECT, list));
            }
            case "CLEAR_ALL_STATUS_EFFECTS":
                return ConsumeEffect.clearAllStatusEffects();
            case "PLAY_SOUND": {
                String sound = effectSection.getString("Sound");
                if (sound == null)
                    throw new ConfigurationFieldException("PlaySound effect '" + effectName + "' is missing 'Sound' field");
                String[] split = sound.split(":");
                if (split.length != 2)
                    throw new ConfigurationFieldException("Invalid sound format: " + sound);
                return ConsumeEffect.playSoundConsumeEffect(Key.key(split[0], split[1]));
            }
            case "TELEPORT_RANDOMLY": {
                double diameter = effectSection.getDouble("Diameter", 16.0);
                return ConsumeEffect.teleportRandomlyEffect((float) diameter);
            }
            default:
                throw new ConfigurationFieldException("Unknown consume effect type: " + effectType);
        }
    }

    /**
     * Reads a potion effect written as
     * {@code "namespace:effect duration amplifier [ambient] [particles] [icon]"}.
     *
     * @param effectString the serialized effect
     * @return the potion effect
     */
    @NotNull
    public static PotionEffect potionEffect(@NotNull String effectString) {
        String[] parts = effectString.split(" ");
        if (parts.length < 3)
            throw new ConfigurationFieldException("Invalid potion effect format: " + effectString);
        String[] namespacedKey = parts[0].split(":");
        if (namespacedKey.length < 2)
            throw new ConfigurationFieldException("Invalid NamespacedKey: " + parts[0]);
        @Nullable PotionEffectType type = RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.MOB_EFFECT)
                .get(Key.key(namespacedKey[0], namespacedKey[1]));
        if (type == null)
            throw new ConfigurationFieldException("Invalid potion effect type: " + parts[0]);
        try {
            int duration = Integer.parseInt(parts[1]);
            int amplifier = Integer.parseInt(parts[2]);
            boolean ambient = parts.length > 3 && Boolean.parseBoolean(parts[3]);
            boolean particles = parts.length <= 4 || Boolean.parseBoolean(parts[4]);
            boolean icon = parts.length <= 5 || Boolean.parseBoolean(parts[5]);
            return new PotionEffect(type, duration, amplifier, ambient, particles, icon);
        } catch (NumberFormatException exception) {
            throw new ConfigurationFieldException("Invalid potion effect parameters in: " + effectString);
        }
    }
}

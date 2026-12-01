package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.papermc.paper.datacomponent.item.consumable.ConsumeEffect;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads consume effects, shared by {@code Consumable.ConsumeEffects} and
 * {@code DeathProtection.DeathEffects}.
 * <p>
 * Each child of the effects section is one effect, with a {@code Type} of:
 * <ul>
 *     <li>{@code APPLY_STATUS_EFFECTS} ({@code apply_effects}): {@code Effects}, {@code Probability} (default 1.0)</li>
 *     <li>{@code REMOVE_STATUS_EFFECTS} ({@code remove_effects}): {@code Effects}, as effect ids or one {@code #tag}</li>
 *     <li>{@code CLEAR_ALL_STATUS_EFFECTS} ({@code clear_all_effects})</li>
 *     <li>{@code PLAY_SOUND} ({@code play_sound}): {@code Sound}</li>
 *     <li>{@code TELEPORT_RANDOMLY} ({@code teleport_randomly}): {@code Diameter} (default 16.0),
 *     {@code DirectionalParticles} (default true)</li>
 * </ul>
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
 *     DirectionalParticles: true
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class ConsumeEffectReader {

    private ConsumeEffectReader() {
    }

    /**
     * Reads every consume effect declared under {@code path}.
     *
     * @param parent the section that holds the effects section
     * @param path   the effects section path
     * @return the effects in declaration order, or an empty list if absent
     */
    @NotNull
    public static List<ConsumeEffect> read(@NotNull ConfigurationSection parent,
                                           @NotNull String path) {
        ConfigurationSection effectsSection = parent.getConfigurationSection(path);
        return effectsSection == null ? List.of() : read(effectsSection);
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
            @Nullable ConsumeEffect effect = read(effectName, effectSection);
            if (effect != null)
                effects.add(effect);
        }
        return effects;
    }

    @Nullable
    private static ConsumeEffect read(@NotNull String effectName,
                                      @NotNull ConfigurationSection effectSection) {
        String effectType = effectSection.getString("Type");
        if (effectType == null)
            throw new ConfigurationFieldException("ConsumeEffect '" + effectName + "' is missing 'Type' field");
        String type = effectType.toLowerCase(Locale.ROOT);
        if (type.startsWith("minecraft:"))
            type = type.substring("minecraft:".length());
        switch (type) {
            case "apply_status_effects", "apply_effects" -> {
                List<PotionEffect> potionEffects = new ArrayList<>();
                float probability = (float) effectSection.getDouble("Probability", 1.0);
                for (String effectString : effectSection.getStringList("Effects")) {
                    potionEffects.add(potionEffect(effectString));
                }
                return ConsumeEffect.applyStatusEffects(potionEffects, probability);
            }
            case "remove_status_effects", "remove_effects" -> {
                var effects = ParserSupport.getKeySet(RegistryKey.MOB_EFFECT, effectSection, "Effects");
                // Without 'Effects' there is nothing to remove, so no effect is added
                return effects == null ? null : ConsumeEffect.removeEffects(effects);
            }
            case "clear_all_status_effects", "clear_all_effects" -> {
                return ConsumeEffect.clearAllStatusEffects();
            }
            case "play_sound" -> {
                String sound = effectSection.getString("Sound");
                if (sound == null)
                    throw new ConfigurationFieldException("PlaySound effect '" + effectName + "' is missing 'Sound' field");
                return ConsumeEffect.playSoundConsumeEffect(ParserSupport.key(sound, effectName + ".Sound"));
            }
            case "teleport_randomly" -> {
                double diameter = effectSection.getDouble("Diameter", 16.0);
                boolean directionalParticles = effectSection.getBoolean("DirectionalParticles", true);
                return ConsumeEffect.teleportRandomlyEffect((float) diameter, directionalParticles);
            }
            default -> throw new ConfigurationFieldException("Unknown consume effect type: " + effectType);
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
        String[] parts = effectString.trim().split(" +");
        if (parts.length < 3)
            throw new ConfigurationFieldException("Invalid potion effect format: " + effectString);
        PotionEffectType type = ParserSupport.registryValue(RegistryKey.MOB_EFFECT, parts[0], effectString);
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

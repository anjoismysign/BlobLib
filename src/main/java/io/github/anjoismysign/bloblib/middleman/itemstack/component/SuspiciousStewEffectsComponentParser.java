package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.SuspiciousStewEffects;
import io.papermc.paper.potion.SuspiciousEffectEntry;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code minecraft:suspicious_stew_effects}: effects given on consumption, as
 * {@code "namespace:effect [duration]"} entries (duration in ticks, default 160).
 * <pre>{@code
 * SuspiciousStewEffects:
 *   - "minecraft:night_vision 100"
 *   - "minecraft:saturation"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class SuspiciousStewEffectsComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.isList("SuspiciousStewEffects"))
            return;
        List<SuspiciousEffectEntry> effects = new ArrayList<>();
        for (String entry : section.getStringList("SuspiciousStewEffects")) {
            String[] parts = entry.trim().split(" +");
            PotionEffectType type = ParserSupport.registryValue(RegistryKey.MOB_EFFECT, parts[0], "SuspiciousStewEffects");
            int duration;
            try {
                duration = parts.length > 1 ? Integer.parseInt(parts[1]) : 160;
            } catch (NumberFormatException exception) {
                throw new ConfigurationFieldException("Invalid duration inside 'SuspiciousStewEffects': " + entry);
            }
            effects.add(SuspiciousEffectEntry.create(type, duration));
        }
        builder.data(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS, SuspiciousStewEffects.suspiciousStewEffects(effects));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var stew = WriterSupport.data(itemStack, DataComponentTypes.SUSPICIOUS_STEW_EFFECTS);
        if (stew == null)
            return;
        section.set("SuspiciousStewEffects", stew.effects().stream()
                .map(entry -> WriterSupport.id(RegistryKey.MOB_EFFECT, entry.effect()) + " " + entry.duration())
                .toList());
    }
}

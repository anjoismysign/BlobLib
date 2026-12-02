package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseEffects;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:use_effects}: movement and vibrations while the item is in
 * continuous use. {@code CanSprint} (false), {@code SpeedMultiplier} (0.2, 0 to 1),
 * {@code InteractVibrations} (true).
 * <pre>{@code
 * UseEffects:
 *   CanSprint: true
 *   SpeedMultiplier: 1.0
 *   InteractVibrations: false
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class UseEffectsComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection effectsSection = section.getConfigurationSection("UseEffects");
        if (effectsSection == null)
            return;
        UseEffects.Builder effects = UseEffects.useEffects();
        ParserSupport.readBoolean(effectsSection, "CanSprint", effects::canSprint);
        ParserSupport.readFloat(effectsSection, "SpeedMultiplier", effects::speedMultiplier);
        ParserSupport.readBoolean(effectsSection, "InteractVibrations", effects::interactVibrations);
        builder.data(DataComponentTypes.USE_EFFECTS, effects.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var effects = WriterSupport.data(itemStack, DataComponentTypes.USE_EFFECTS);
        if (effects == null)
            return;
        ConfigurationSection effectsSection = section.createSection("UseEffects");
        effectsSection.set("CanSprint", effects.canSprint());
        effectsSection.set("SpeedMultiplier", (double) effects.speedMultiplier());
        effectsSection.set("InteractVibrations", effects.interactVibrations());
    }
}

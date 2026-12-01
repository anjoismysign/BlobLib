package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseEffects;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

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
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:consumable}: the item can be consumed on use.
 * See {@link ConsumeEffectReader} for the {@code ConsumeEffects} format.
 * <pre>{@code
 * Consumable:
 *   ConsumeSeconds: 1.6
 *   Animation: EAT
 *   HasConsumeParticles: true
 *   ConsumeEffects:
 *     Cleanse:
 *       Type: CLEAR_ALL_STATUS_EFFECTS
 * }</pre>
 */
@SuppressWarnings("UnstableApiUsage")
public final class ConsumableComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection consumableSection = section.getConfigurationSection("Consumable");
        if (consumableSection == null)
            return;
        var consumable = Consumable.consumable();
        if (consumableSection.isDouble("ConsumeSeconds"))
            consumable.consumeSeconds((float) consumableSection.getDouble("ConsumeSeconds"));
        if (consumableSection.isBoolean("HasConsumeParticles"))
            consumable.hasConsumeParticles(consumableSection.getBoolean("HasConsumeParticles"));
        if (consumableSection.isString("Animation")) {
            String animation = consumableSection.getString("Animation");
            try {
                consumable.animation(ItemUseAnimation.valueOf(animation));
            } catch (IllegalArgumentException exception) {
                throw new ConfigurationFieldException("Consumable.Animation is not a valid ItemUseAnimation");
            }
        }
        ConfigurationSection effectsSection = consumableSection.getConfigurationSection("ConsumeEffects");
        if (effectsSection != null)
            consumable.addEffects(ConsumeEffectReader.read(effectsSection));
        builder.consumable(consumable.build());
    }
}

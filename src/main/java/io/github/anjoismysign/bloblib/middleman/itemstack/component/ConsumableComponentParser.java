package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;

/**
 * {@code minecraft:consumable}: the item can be consumed on use.
 * <ul>
 *     <li>{@code ConsumeSeconds}: time to consume, defaults to 1.6.</li>
 *     <li>{@code Animation}: NONE, EAT, DRINK, BLOCK, BOW, SPEAR, CROSSBOW,
 *     SPYGLASS, TOOT_HORN, BRUSH, BUNDLE or TRIDENT. Defaults to EAT.</li>
 *     <li>{@code Sound}: sound event id, defaults to {@code entity.generic.eat}.</li>
 *     <li>{@code HasConsumeParticles}: defaults to true.</li>
 *     <li>{@code ConsumeEffects}: see {@link ConsumeEffectReader}.</li>
 * </ul>
 * <pre>{@code
 * Consumable:
 *   ConsumeSeconds: 3.0
 *   Animation: EAT
 *   Sound: "minecraft:entity.generic.eat"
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
        @Nullable Float consumeSeconds = ParserSupport.getFloat(consumableSection, "ConsumeSeconds");
        if (consumeSeconds != null)
            consumable.consumeSeconds(consumeSeconds);
        if (consumableSection.isBoolean("HasConsumeParticles"))
            consumable.hasConsumeParticles(consumableSection.getBoolean("HasConsumeParticles"));
        @Nullable String animation = consumableSection.getString("Animation");
        if (animation != null)
            consumable.animation(ParserSupport.enumValue(ItemUseAnimation.class, animation, "Consumable.Animation"));
        @Nullable Key sound = ParserSupport.getKey(consumableSection, "Sound");
        if (sound != null)
            consumable.sound(sound);
        consumable.addEffects(ConsumeEffectReader.read(consumableSection, "ConsumeEffects"));
        builder.consumable(consumable.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var consumable = WriterSupport.data(itemStack, DataComponentTypes.CONSUMABLE);
        if (consumable == null)
            return;
        ConfigurationSection consumableSection = section.createSection("Consumable");
        consumableSection.set("ConsumeSeconds", (double) consumable.consumeSeconds());
        consumableSection.set("Animation", consumable.animation().name());
        WriterSupport.setKey(consumableSection, "Sound", consumable.sound());
        consumableSection.set("HasConsumeParticles", consumable.hasConsumeParticles());
        WriterSupport.consumeEffects(consumableSection, "ConsumeEffects", consumable.consumeEffects());
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DeathProtection;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:death_protection}: saves the holder from dying, like a totem.
 * {@code DeathEffects} uses the {@link ConsumeEffectReader} format.
 * <pre>{@code
 * DeathProtection: true
 *
 * DeathProtection:
 *   DeathEffects:
 *     Cleanse:
 *       Type: CLEAR_ALL_STATUS_EFFECTS
 *     Regen:
 *       Type: APPLY_STATUS_EFFECTS
 *       Effects:
 *         - "minecraft:regeneration 900 1"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class DeathProtectionComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isBoolean("DeathProtection")) {
            if (section.getBoolean("DeathProtection"))
                builder.data(DataComponentTypes.DEATH_PROTECTION, DeathProtection.deathProtection().build());
            return;
        }
        ConfigurationSection protectionSection = section.getConfigurationSection("DeathProtection");
        if (protectionSection == null)
            return;
        builder.data(DataComponentTypes.DEATH_PROTECTION,
                DeathProtection.deathProtection(ConsumeEffectReader.read(protectionSection, "DeathEffects")));
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var protection = WriterSupport.data(itemStack, DataComponentTypes.DEATH_PROTECTION);
        if (protection == null)
            return;
        if (protection.deathEffects().isEmpty()) {
            section.set("DeathProtection", true);
            return;
        }
        WriterSupport.consumeEffects(section.createSection("DeathProtection"), "DeathEffects", protection.deathEffects());
    }
}

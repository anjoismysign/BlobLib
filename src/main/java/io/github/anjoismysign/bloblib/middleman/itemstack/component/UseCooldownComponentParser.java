package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseCooldown;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:use_cooldown}: cooldown applied after use. A number sets
 * {@code Seconds}; {@code CooldownGroup} makes items share a cooldown by id
 * instead of by item type.
 * <pre>{@code
 * UseCooldown: 10
 *
 * UseCooldown:
 *   Seconds: 10
 *   CooldownGroup: "mypack:pearls"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class UseCooldownComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection cooldownSection = section.getConfigurationSection("UseCooldown");
        @Nullable Float seconds = cooldownSection != null
                ? ParserSupport.getFloat(cooldownSection, "Seconds")
                : ParserSupport.getFloat(section, "UseCooldown");
        if (seconds == null) {
            if (cooldownSection != null)
                throw new ConfigurationFieldException("'UseCooldown.Seconds' is not set");
            return;
        }
        UseCooldown.Builder cooldown = UseCooldown.useCooldown(seconds);
        if (cooldownSection != null)
            ParserSupport.readKey(cooldownSection, "CooldownGroup", cooldown::cooldownGroup);
        builder.data(DataComponentTypes.USE_COOLDOWN, cooldown.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var cooldown = WriterSupport.data(itemStack, DataComponentTypes.USE_COOLDOWN);
        if (cooldown == null)
            return;
        ConfigurationSection cooldownSection = section.createSection("UseCooldown");
        cooldownSection.set("Seconds", (double) cooldown.seconds());
        WriterSupport.setKey(cooldownSection, "CooldownGroup", cooldown.cooldownGroup());
    }
}

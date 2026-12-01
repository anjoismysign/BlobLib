package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Fireworks;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * {@code minecraft:fireworks}: a firework rocket. {@code FlightDuration} is 0 to 255
 * (default 1). {@code Explosions} is a section of explosions, each written as in
 * {@link FireworkExplosionComponentParser}.
 * <pre>{@code
 * Fireworks:
 *   FlightDuration: 2
 *   Explosions:
 *     First:
 *       Shape: large_ball
 *       Colors: ["#00FFFF"]
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class FireworksComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection fireworksSection = section.getConfigurationSection("Fireworks");
        if (fireworksSection == null)
            return;
        Fireworks.Builder fireworks = Fireworks.fireworks();
        ParserSupport.readInt(fireworksSection, "FlightDuration", fireworks::flightDuration);
        ConfigurationSection explosionsSection = fireworksSection.getConfigurationSection("Explosions");
        if (explosionsSection != null) {
            for (String key : explosionsSection.getKeys(false)) {
                ConfigurationSection explosionSection = explosionsSection.getConfigurationSection(key);
                if (explosionSection != null)
                    fireworks.addEffect(FireworkExplosionComponentParser.explosion(explosionSection, "Fireworks.Explosions." + key));
            }
        }
        builder.data(DataComponentTypes.FIREWORKS, fireworks.build());
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.FireworkEffect;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:firework_explosion}: the explosion of a firework star.
 * {@code Shape} is small_ball (default), large_ball, star, creeper or burst
 * (Bukkit names also work). {@code Colors} and {@code FadeColors} are color
 * lists (see {@link ParserSupport#color}). {@code HasTrail}, {@code HasTwinkle}
 * default to false.
 * <pre>{@code
 * FireworkExplosion:
 *   Shape: star
 *   Colors: ["#FF0000", "255,255,0"]
 *   FadeColors: ["#FFFFFF"]
 *   HasTrail: true
 *   HasTwinkle: false
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class FireworkExplosionComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection explosionSection = section.getConfigurationSection("FireworkExplosion");
        if (explosionSection != null)
            builder.data(DataComponentTypes.FIREWORK_EXPLOSION, explosion(explosionSection, "FireworkExplosion"));
    }

    /**
     * Reads one firework explosion.
     *
     * @param explosionSection the explosion section
     * @param path             its YAML path, for error messages
     */
    @NotNull
    static FireworkEffect explosion(@NotNull ConfigurationSection explosionSection,
                                    @NotNull String path) {
        String shape = explosionSection.getString("Shape", "small_ball");
        @Nullable FireworkEffect.Type type = FireworkEffect.Type.NAMES.value(shape.toLowerCase(Locale.ROOT));
        if (type == null)
            type = ParserSupport.enumValue(FireworkEffect.Type.class, shape, path + ".Shape");
        return FireworkEffect.builder()
                .with(type)
                .withColor(ParserSupport.getColors(explosionSection, "Colors"))
                .withFade(ParserSupport.getColors(explosionSection, "FadeColors"))
                .trail(explosionSection.getBoolean("HasTrail", false))
                .flicker(explosionSection.getBoolean("HasTwinkle", false))
                .build();
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var explosion = WriterSupport.data(itemStack, DataComponentTypes.FIREWORK_EXPLOSION);
        if (explosion != null)
            writeExplosion(explosion, section.createSection("FireworkExplosion"));
    }

    static void writeExplosion(@NotNull FireworkEffect explosion,
                               @NotNull ConfigurationSection explosionSection) {
        explosionSection.set("Shape", explosion.getType().name());
        if (!explosion.getColors().isEmpty())
            explosionSection.set("Colors", WriterSupport.colors(explosion.getColors()));
        if (!explosion.getFadeColors().isEmpty())
            explosionSection.set("FadeColors", WriterSupport.colors(explosion.getFadeColors()));
        explosionSection.set("HasTrail", explosion.hasTrail());
        explosionSection.set("HasTwinkle", explosion.hasFlicker());
    }
}

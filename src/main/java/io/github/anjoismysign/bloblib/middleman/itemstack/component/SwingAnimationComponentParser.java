package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.item.SwingAnimation;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;

/**
 * {@code minecraft:attack_animation} ({@code AttackAnimation}) and
 * {@code minecraft:interact_animation} ({@code InteractAnimation}): the arm swing
 * played when the item attacks or interacts. {@code Type} is WHACK (default),
 * STAB or NONE; {@code Duration} is in ticks (default 6).
 * <pre>{@code
 * AttackAnimation:
 *   Type: STAB
 *   Duration: 10
 * InteractAnimation:
 *   Type: NONE
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class SwingAnimationComponentParser implements ComponentParser {

    private final String path;
    private final DataComponentType.Valued<SwingAnimation> type;

    /**
     * @param path the YAML key
     * @param type the component it sets
     */
    public SwingAnimationComponentParser(@NotNull String path,
                                         @NotNull DataComponentType.Valued<SwingAnimation> type) {
        this.path = path;
        this.type = type;
    }

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection animationSection = section.getConfigurationSection(path);
        if (animationSection == null)
            return;
        SwingAnimation.Builder animation = SwingAnimation.swingAnimation();
        @Nullable String animationType = animationSection.getString("Type");
        if (animationType != null)
            animation.type(ParserSupport.enumValue(SwingAnimation.Animation.class, animationType, path + ".Type"));
        ParserSupport.readInt(animationSection, "Duration", animation::duration);
        builder.data(type, animation.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var animation = WriterSupport.data(itemStack, type);
        if (animation == null)
            return;
        ConfigurationSection animationSection = section.createSection(path);
        animationSection.set("Type", animation.type().name());
        animationSection.set("Duration", animation.duration());
    }
}

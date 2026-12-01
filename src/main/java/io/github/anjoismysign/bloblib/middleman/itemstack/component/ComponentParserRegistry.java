package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Ordered list of the {@link ComponentParser}s that
 * {@link io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackReader}
 * runs on every item section. Parsers run in registration order, which matters
 * where components overlap: for example, tooltip flags run after the
 * components they hide.
 */
public final class ComponentParserRegistry {

    private static final List<ComponentParser> PARSERS = new CopyOnWriteArrayList<>(List.of(
            new AmountComponentParser(),
            new DamageComponentParser(),
            new RepairCostComponentParser(),
            new ArmorTrimComponentParser(),
            new HideTooltipComponentParser(),
            new EnchantmentGlintOverrideComponentParser(),
            new FireResistantComponentParser(),
            new MaxStackSizeComponentParser(),
            new MaxDamageComponentParser(),
            new RarityComponentParser(),
            new TooltipStyleComponentParser(),
            new EquippableComponentParser(),
            new GliderComponentParser(),
            new ConsumableComponentParser(),
            new ToolComponentParser(),
            new FoodComponentParser(),
            new UnbreakableComponentParser(),
            new ColorComponentParser(),
            new EnchantmentsComponentParser(),
            new CustomModelDataComponentParser(),
            new ItemModelComponentParser(),
            new AttributesComponentParser(),
            new ItemFlagsComponentParser()
    ));

    private ComponentParserRegistry() {
    }

    /**
     * @return an ordered snapshot of the registered parsers
     */
    @NotNull
    public static List<ComponentParser> parsers() {
        return List.copyOf(PARSERS);
    }

    /**
     * Appends a parser, so it runs after every parser registered before it.
     *
     * @param parser the parser to add
     */
    public static void register(@NotNull ComponentParser parser) {
        PARSERS.add(Objects.requireNonNull(parser, "'parser' cannot be null"));
    }

    /**
     * Runs every registered parser, in order, on {@code section}.
     *
     * @param section the {@code ItemStack} section of the item definition
     * @param builder the builder of the item being built
     */
    public static void apply(@NotNull ConfigurationSection section,
                             @NotNull ItemStackBuilder builder) {
        for (ComponentParser parser : PARSERS) {
            parser.parse(section, builder);
        }
    }
}

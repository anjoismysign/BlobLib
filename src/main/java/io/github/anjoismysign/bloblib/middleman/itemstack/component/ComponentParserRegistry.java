package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentTypes;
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
 * components they hide, and {@code TooltipDisplay} runs last so it adds to
 * what the flags hid.
 */
@SuppressWarnings("UnstableApiUsage")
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
            new AttackRangeComponentParser(),
            new SwingAnimationComponentParser("AttackAnimation", DataComponentTypes.ATTACK_ANIMATION),
            new SwingAnimationComponentParser("InteractAnimation", DataComponentTypes.INTERACT_ANIMATION),
            new BlocksAttacksComponentParser(),
            new BreakSoundComponentParser(),
            new BundleContentsComponentParser(),
            new AdventurePredicateComponentParser("CanBreak", DataComponentTypes.CAN_BREAK),
            new AdventurePredicateComponentParser("CanPlaceOn", DataComponentTypes.CAN_PLACE_ON),
            new ChargedProjectilesComponentParser(),
            new ContainerComponentParser(),
            new ContainerLootComponentParser(),
            new DamageResistantComponentParser(),
            new DamageTypeComponentParser(),
            new DeathProtectionComponentParser(),
            new DyeComponentParser(),
            new DyedColorComponentParser(),
            new EnchantableComponentParser(),
            new FireworkExplosionComponentParser(),
            new FireworksComponentParser(),
            new InstrumentComponentParser(),
            new IntangibleProjectileComponentParser(),
            new JukeboxPlayableComponentParser(),
            new KineticWeaponComponentParser(),
            new LodestoneTrackerComponentParser(),
            new MapIdComponentParser(),
            new MapDecorationsComponentParser(),
            new MinimumAttackChargeComponentParser(),
            new MobVisibilityComponentParser(),
            new NoteBlockSoundComponentParser(),
            new OminousBottleAmplifierComponentParser(),
            new PiercingWeaponComponentParser(),
            new PotionContentsComponentParser(),
            new PotionDurationScaleComponentParser(),
            new ProfileComponentParser(),
            new ProvidesBannerPatternsComponentParser(),
            new ProvidesTrimMaterialComponentParser(),
            new ProvidesPotteryPatternComponentParser(),
            new RecipesComponentParser(),
            new RepairableComponentParser(),
            new StoredEnchantmentsComponentParser(),
            new SuspiciousStewEffectsComponentParser(),
            new UseCooldownComponentParser(),
            new UseEffectsComponentParser(),
            new UseRemainderComponentParser(),
            new VillagerFoodComponentParser(),
            new WeaponComponentParser(),
            new WritableBookContentComponentParser(),
            new WrittenBookContentComponentParser(),
            new BannerPatternsComponentParser(),
            new BaseColorComponentParser(),
            new PotDecorationsComponentParser(),
            new SignTextComponentParser("SignTextFront", DataComponentTypes.SIGN_TEXT_FRONT),
            new SignTextComponentParser("SignTextBack", DataComponentTypes.SIGN_TEXT_BACK),
            new WaxedComponentParser(),
            new SulfurCubeContentComponentParser(),
            new ItemFlagsComponentParser(),
            new TooltipDisplayComponentParser()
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

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.PotionContents;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:potion_contents}: base potion, custom effects and color.
 * A plain string sets only the base potion. {@code CustomEffects} uses the
 * {@code "namespace:effect duration amplifier [ambient] [particles] [icon]"} format.
 * {@code CustomName} is the translation key suffix used for the item name.
 * <pre>{@code
 * PotionContents: "minecraft:swiftness"
 *
 * PotionContents:
 *   Potion: "minecraft:long_swiftness"
 *   CustomColor: "#33CCFF"
 *   CustomName: "speedy"
 *   CustomEffects:
 *     - "minecraft:jump_boost 600 1"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class PotionContentsComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isString("PotionContents")) {
            builder.data(DataComponentTypes.POTION_CONTENTS, PotionContents.potionContents()
                    .potion(ParserSupport.registryValue(RegistryKey.POTION, section.getString("PotionContents"), "PotionContents"))
                    .build());
            return;
        }
        ConfigurationSection potionSection = section.getConfigurationSection("PotionContents");
        if (potionSection == null)
            return;
        PotionContents.Builder potion = PotionContents.potionContents();
        @Nullable String base = potionSection.getString("Potion");
        if (base != null)
            potion.potion(ParserSupport.registryValue(RegistryKey.POTION, base, "PotionContents.Potion"));
        potion.customColor(ParserSupport.getColor(potionSection, "CustomColor"));
        potion.customName(potionSection.getString("CustomName"));
        for (String effect : potionSection.getStringList("CustomEffects")) {
            potion.addCustomEffect(ConsumeEffectReader.potionEffect(effect));
        }
        builder.data(DataComponentTypes.POTION_CONTENTS, potion.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var potion = WriterSupport.data(itemStack, DataComponentTypes.POTION_CONTENTS);
        if (potion == null)
            return;
        ConfigurationSection potionSection = section.createSection("PotionContents");
        if (potion.potion() != null)
            potionSection.set("Potion", WriterSupport.id(RegistryKey.POTION, potion.potion()));
        if (potion.customColor() != null)
            potionSection.set("CustomColor", WriterSupport.color(potion.customColor()));
        if (potion.customName() != null)
            potionSection.set("CustomName", potion.customName());
        if (!potion.customEffects().isEmpty())
            potionSection.set("CustomEffects", potion.customEffects().stream().map(WriterSupport::potionEffect).toList());
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.PotDecorations;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:pot_decorations}: the item on each side of a decorated pot
 * ({@code Back}, {@code Left}, {@code Right}, {@code Front}), by item id.
 * Paper exposes item types only, so per-side item components are not supported.
 * <pre>{@code
 * PotDecorations:
 *   Front: "minecraft:skull_pottery_sherd"
 *   Back: "minecraft:brick"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class PotDecorationsComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection potSection = section.getConfigurationSection("PotDecorations");
        if (potSection == null)
            return;
        builder.data(DataComponentTypes.POT_DECORATIONS, PotDecorations.potDecorations(
                side(potSection, "Back"), side(potSection, "Left"), side(potSection, "Right"), side(potSection, "Front")));
    }

    @Nullable
    private static ItemType side(@NotNull ConfigurationSection potSection,
                                 @NotNull String path) {
        @Nullable String item = potSection.getString(path);
        return item == null ? null : ParserSupport.registryValue(RegistryKey.ITEM, item, "PotDecorations." + path);
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var pot = WriterSupport.data(itemStack, DataComponentTypes.POT_DECORATIONS);
        if (pot == null)
            return;
        ConfigurationSection potSection = section.createSection("PotDecorations");
        writeSide(potSection, "Back", pot.back());
        writeSide(potSection, "Left", pot.left());
        writeSide(potSection, "Right", pot.right());
        writeSide(potSection, "Front", pot.front());
    }

    private static void writeSide(@NotNull ConfigurationSection potSection,
                                  @NotNull String path,
                                  @Nullable ItemType item) {
        if (item != null)
            potSection.set(path, WriterSupport.id(RegistryKey.ITEM, item));
    }
}

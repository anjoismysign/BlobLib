package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import org.bukkit.inventory.ItemStack;
import java.util.Comparator;

/**
 * {@code minecraft:tooltip_display}: hides the whole tooltip or the tooltip lines
 * of chosen components. Runs after {@link ItemFlagsComponentParser} and adds to
 * what it hid. {@code HiddenComponents} takes component ids.
 * <pre>{@code
 * TooltipDisplay:
 *   HideTooltip: false
 *   HiddenComponents:
 *     - "minecraft:jukebox_playable"
 *     - "minecraft:instrument"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class TooltipDisplayComponentParser implements ComponentParser {

    /**
     * What {@link ItemFlagsComponentParser} hides when {@code ShowAllItemFlags} is not set.
     */
    private static final Set<DataComponentType> DEFAULT_HIDDEN = Set.of(
            DataComponentTypes.ATTRIBUTE_MODIFIERS,
            DataComponentTypes.ENCHANTMENTS,
            DataComponentTypes.CAN_BREAK,
            DataComponentTypes.CAN_PLACE_ON,
            DataComponentTypes.POTION_CONTENTS,
            DataComponentTypes.POTION_DURATION_SCALE,
            DataComponentTypes.DYED_COLOR,
            DataComponentTypes.TRIM,
            DataComponentTypes.UNBREAKABLE,
            DataComponentTypes.STORED_ENCHANTMENTS);
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection displaySection = section.getConfigurationSection("TooltipDisplay");
        if (displaySection == null)
            return;
        @Nullable TooltipDisplay current = builder.getData(DataComponentTypes.TOOLTIP_DISPLAY);
        Set<DataComponentType> hidden = new HashSet<>();
        boolean hideTooltip = false;
        if (current != null) {
            hidden.addAll(current.hiddenComponents());
            hideTooltip = current.hideTooltip();
        }
        for (String component : displaySection.getStringList("HiddenComponents")) {
            hidden.add(ParserSupport.registryValue(RegistryKey.DATA_COMPONENT_TYPE, component, "TooltipDisplay.HiddenComponents"));
        }
        hideTooltip = displaySection.getBoolean("HideTooltip", hideTooltip);
        builder.data(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .hideTooltip(hideTooltip)
                .hiddenComponents(hidden)
                .build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable TooltipDisplay display = itemStack.getData(DataComponentTypes.TOOLTIP_DISPLAY);
        boolean hideTooltip = display != null && display.hideTooltip();
        Set<DataComponentType> hidden = display == null ? Set.of() : display.hiddenComponents();
        if (hideTooltip) {
            // ItemFlags skips its default hiding when HideToolTip is set
            section.set("HideToolTip", true);
        } else if (hidden.equals(DEFAULT_HIDDEN)) {
            // ItemFlags hides exactly these by default
            return;
        } else {
            section.set("ShowAllItemFlags", true);
        }
        if (hidden.isEmpty())
            return;
        section.set("TooltipDisplay.HiddenComponents", hidden.stream()
                .map(WriterSupport::id)
                .sorted(Comparator.naturalOrder())
                .toList());
    }
}

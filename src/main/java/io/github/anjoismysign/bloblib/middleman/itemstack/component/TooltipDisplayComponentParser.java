package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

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
}

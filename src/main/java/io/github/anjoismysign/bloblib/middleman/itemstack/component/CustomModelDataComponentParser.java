package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.github.anjoismysign.bloblib.translatable.TranslatableItem;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * {@code minecraft:custom_model_data}: values read by item model definitions.
 * The legacy integer form sets a single float. The section form has
 * {@code Floats}, {@code Flags}, {@code Strings} and {@code Colors} lists
 * (colors as in {@link ParserSupport#color}).
 * <pre>{@code
 * CustomModelData: 1001
 *
 * CustomModelData:
 *   Floats: [4.0, 5.6]
 *   Flags: [true, false]
 *   Strings: ["mypack:ruby"]
 *   Colors: ["#7F00FF", "255,0,0"]
 * }</pre>
 */
@SuppressWarnings("UnstableApiUsage")
public final class CustomModelDataComponentParser implements ComponentParser {

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isInt("CustomModelData")) {
            builder.customModelData(section.getInt("CustomModelData"));
            return;
        }
        ConfigurationSection dataSection = section.getConfigurationSection("CustomModelData");
        if (dataSection == null)
            return;
        CustomModelData.Builder data = CustomModelData.customModelData();
        for (Object value : dataSection.getList("Floats", List.of())) {
            if (!(value instanceof Number number))
                throw new ConfigurationFieldException("'CustomModelData.Floats' has a non-number: " + value);
            data.addFloat(number.floatValue());
        }
        for (Object value : dataSection.getList("Flags", List.of())) {
            if (!(value instanceof Boolean flag))
                throw new ConfigurationFieldException("'CustomModelData.Flags' has a non-boolean: " + value);
            data.addFlag(flag);
        }
        data.addStrings(dataSection.getStringList("Strings"));
        data.addColors(ParserSupport.getColors(dataSection, "Colors"));
        builder.data(DataComponentTypes.CUSTOM_MODEL_DATA, data.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var data = WriterSupport.data(itemStack, DataComponentTypes.CUSTOM_MODEL_DATA);
        if (data == null)
            return;
        // TranslatableItem markers are added back when the TranslatableItem is built
        List<String> strings = data.strings().stream()
                .filter(string -> !string.startsWith(TranslatableItem.KEY_PREFIX))
                .filter(string -> !string.startsWith(TranslatableItem.LOCALE_PREFIX))
                .toList();
        if (data.floats().isEmpty() && data.flags().isEmpty() && strings.isEmpty() && data.colors().isEmpty())
            return;
        ConfigurationSection dataSection = section.createSection("CustomModelData");
        if (!data.floats().isEmpty())
            dataSection.set("Floats", data.floats().stream().map(Float::doubleValue).toList());
        if (!data.flags().isEmpty())
            dataSection.set("Flags", data.flags());
        if (!strings.isEmpty())
            dataSection.set("Strings", strings);
        if (!data.colors().isEmpty())
            dataSection.set("Colors", WriterSupport.colors(data.colors()));
    }
}

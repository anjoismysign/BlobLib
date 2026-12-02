package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.item.SignText;
import org.bukkit.DyeColor;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import org.bukkit.inventory.ItemStack;
import io.papermc.paper.datacomponent.DataComponentTypes;

/**
 * {@code minecraft:sign_text_front} ({@code SignTextFront}) and
 * {@code minecraft:sign_text_back} ({@code SignTextBack}): text placed on a sign
 * item. {@code Messages} holds up to four lines (MiniMessage when the item uses
 * {@code minimessage}); {@code Color} is a dye color (default BLACK);
 * {@code HasGlowingText} defaults to false.
 * <pre>{@code
 * SignTextFront:
 *   Messages:
 *     - ""
 *     - "&6Welcome"
 *   Color: WHITE
 *   HasGlowingText: true
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class SignTextComponentParser implements ComponentParser {

    private final String path;
    private final DataComponentType.Valued<SignText> type;

    /**
     * @param path the YAML key
     * @param type the component it sets
     */
    public SignTextComponentParser(@NotNull String path,
                                   @NotNull DataComponentType.Valued<SignText> type) {
        this.path = path;
        this.type = type;
    }

    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection signSection = section.getConfigurationSection(path);
        if (signSection == null)
            return;
        List<String> messages = signSection.getStringList("Messages");
        if (messages.size() > 4)
            throw new ConfigurationFieldException("'" + path + ".Messages' has more than four lines");
        boolean miniMessage = ParserSupport.isMiniMessage(section);
        SignText.Builder text = SignText.signText();
        for (int line = 0; line < messages.size(); line++) {
            text.line(line, ParserSupport.text(messages.get(line), miniMessage));
        }
        @Nullable String color = signSection.getString("Color");
        if (color != null)
            text.color(ParserSupport.enumValue(DyeColor.class, color, path + ".Color"));
        ParserSupport.readBoolean(signSection, "HasGlowingText", text::hasGlowingText);
        builder.data(type, text.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var sign = WriterSupport.data(itemStack, type);
        if (sign == null)
            return;
        ConfigurationSection signSection = section.createSection(path);
        signSection.set("Messages", sign.lines().stream().map(line -> WriterSupport.text(section, format, line)).toList());
        signSection.set("Color", sign.color().name());
        signSection.set("HasGlowingText", sign.hasGlowingText());
    }
}

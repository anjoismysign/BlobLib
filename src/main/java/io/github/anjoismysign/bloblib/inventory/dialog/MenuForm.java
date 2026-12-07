package io.github.anjoismysign.bloblib.inventory.dialog;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.SimpleForm;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Shows a {@link DialogMenu} to a Bedrock player as a Geyser simple form.
 * <p>
 * Kept apart from {@link DialogMenu} so that Geyser's classes are only loaded
 * once a Bedrock player is known to be online.
 */
final class MenuForm {
    private MenuForm() {
    }

    /**
     * @param player    the Bedrock player
     * @param title     the menu's title
     * @param body      the menu's body, as text
     * @param entries   the menu's buttons
     * @param exitLabel the text on the exit button, the last one, which closing the form also clicks
     * @param run       runs what the player chose
     * @param exit      what happens when leaving
     * @return false if the form couldn't be sent
     */
    static boolean send(@NotNull Player player,
                        @NotNull Component title,
                        @NotNull List<Component> body,
                        @NotNull List<DialogMenu.Entry> entries,
                        @NotNull Component exitLabel,
                        @NotNull Consumer<Runnable> run,
                        @NotNull Runnable exit) {
        Locale locale = player.locale();
        SimpleForm.Builder builder = SimpleForm.builder()
                .title(legacy(title, locale));
        if (!body.isEmpty())
            builder.content(legacy(Component.join(JoinConfiguration.newlines(), body), locale));
        for (DialogMenu.Entry entry : entries) {
            builder.button(button(entry, locale));
        }
        builder.button(legacy(exitLabel, locale));
        builder.validResultHandler(response -> {
            int id = response.clickedButtonId();
            run.accept(id >= 0 && id < entries.size() ? entries.get(id).onClick() : exit);
        });
        builder.closedOrInvalidResultHandler(() -> run.accept(exit));
        return BedrockForms.send(player, builder);
    }

    /**
     * A form button can't show a tooltip: its first line goes under the label instead.
     */
    @NotNull
    private static String button(@NotNull DialogMenu.Entry entry, @NotNull Locale locale) {
        String label = legacy(entry.label(), locale);
        @Nullable Component tooltip = entry.tooltip();
        if (tooltip == null)
            return label;
        String firstLine = legacy(tooltip, locale).lines().findFirst().orElse("");
        return firstLine.isBlank() ? label : label + "\n§r" + firstLine;
    }

    /**
     * Text with legacy color codes (§), which Bedrock forms understand, in the locale.
     * Translatable text no server translator knows shows its fallback.
     */
    @NotNull
    private static String legacy(@NotNull Component component, @NotNull Locale locale) {
        return LegacyComponentSerializer.legacySection().serialize(GlobalTranslator.render(component, locale));
    }
}

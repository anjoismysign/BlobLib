package io.github.anjoismysign.bloblib.inventory.dialog;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemForm;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.cumulus.util.FormImage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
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
     * @param formTitle the form's title, with legacy color codes (§), or null to use the menu's title
     * @param content   the lines above the buttons, with legacy color codes (§), or null for none
     * @param body      the menu's body, as text, shown after the content
     * @param entries   the menu's buttons
     * @param run       runs what the player chose
     * @param dismiss   what happens when the player closes the form without clicking a button
     * @return false if the form couldn't be sent
     */
    static boolean send(@NotNull Player player,
                        @NotNull Component title,
                        @Nullable String formTitle,
                        @Nullable List<String> content,
                        @NotNull List<Component> body,
                        @NotNull List<DialogMenu.Entry> entries,
                        @NotNull Consumer<Runnable> run,
                        @NotNull Runnable dismiss) {
        Locale locale = player.locale();
        SimpleForm.Builder builder = SimpleForm.builder()
                .title(formTitle == null ? legacy(title, locale) : formTitle);
        List<String> lines = new ArrayList<>();
        if (content != null) {
            lines.addAll(content);
        }
        if (!body.isEmpty()) {
            lines.add(legacy(Component.join(JoinConfiguration.newlines(), body), locale));
        }
        if (!lines.isEmpty()) {
            builder.content(String.join("\n", lines));
        }
        for (DialogMenu.Entry entry : entries) {
            String text = button(entry, locale);
            @Nullable String image = entry.form().image();
            if (image == null) {
                builder.button(text);
            } else {
                builder.button(text, image.startsWith("http://") || image.startsWith("https://")
                        ? FormImage.Type.URL : FormImage.Type.PATH, image);
            }
        }
        builder.validResultHandler(response -> {
            int id = response.clickedButtonId();
            run.accept(id >= 0 && id < entries.size() ? entries.get(id).onClick() : dismiss);
        });
        builder.closedOrInvalidResultHandler(() -> run.accept(dismiss));
        return BedrockForms.send(player, builder);
    }

    /**
     * A form button can't show a tooltip: a line goes under the label instead.
     * The item's 'Form.Label' and 'Form.Tooltip' (see {@link ItemForm}) come first, and keep their
     * formatting codes, since an admin wrote them for the form. Else the item's name and the first
     * line of its tooltip are used, without their formatting codes.
     */
    @NotNull
    private static String button(@NotNull DialogMenu.Entry entry, @NotNull Locale locale) {
        ItemForm form = entry.form();
        String label = form.label() != null
                ? form.label()
                : stripCodes(legacy(entry.label(), locale));
        String secondLine;
        if (form.tooltip() != null) {
            secondLine = form.tooltip();
        } else {
            @Nullable Component tooltip = entry.tooltip();
            secondLine = tooltip == null
                    ? ""
                    : stripCodes(legacy(tooltip, locale).lines().findFirst().orElse(""));
        }
        // §r so the label's formatting doesn't carry over to the second line.
        return secondLine.isBlank() ? label : label + "\n§r" + secondLine;
    }

    @NotNull
    private static String stripCodes(@NotNull String text) {
        return text.replaceAll("§.", "");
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

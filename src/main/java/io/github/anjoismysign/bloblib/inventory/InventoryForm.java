package io.github.anjoismysign.bloblib.inventory;

import io.github.anjoismysign.bloblib.utility.TextColor;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * How an inventory is shown to Bedrock players (through Geyser) as a form, read from its 'Form' section:
 * <pre>
 * Form:
 *   Enabled: true          # false keeps the inventory for Bedrock players
 *   Title: "&amp;8Shop"        # instead of the inventory's 'Title'
 *   Content:                # the lines above the buttons, none if missing
 *     - "&amp;7Pick one"
 * </pre>
 * Every field is optional. 'Title' and 'Content' use legacy color codes (&amp;), like 'Title' does.
 *
 * @param enabled whether Bedrock players are shown a form instead of the inventory
 * @param title   the form's title, or null to use the inventory's title
 * @param content the text above the form's buttons, its 'Content' lines joined with newlines, or null for none
 */
public record InventoryForm(boolean enabled,
                            @Nullable String title,
                            @Nullable String content) {

    public static final String SECTION = "Form";
    public static final String ENABLED = "Enabled";
    public static final String TITLE = "Title";
    public static final String CONTENT = "Content";

    public static final boolean DEFAULT_ENABLED = true;

    /**
     * A form with nothing of its own: enabled, with the inventory's title and no content.
     */
    public static final InventoryForm DEFAULT = new InventoryForm(DEFAULT_ENABLED, null, null);

    /**
     * Reads the 'Form' section of an inventory.
     * Only fields inside the section are read: a missing section, or a 'Form' that isn't one, reads as {@link #DEFAULT}.
     *
     * @param inventorySection the inventory's section
     * @return the form
     */
    @NotNull
    public static InventoryForm read(@NotNull ConfigurationSection inventorySection) {
        Objects.requireNonNull(inventorySection, "'inventorySection' cannot be null");
        @Nullable String title = inventorySection.getString(SECTION + "." + TITLE, null);
        String contentPath = SECTION + "." + CONTENT;
        @Nullable List<String> content = inventorySection.isList(contentPath)
                ? inventorySection.getStringList(contentPath)
                : null;
        return new InventoryForm(inventorySection.getBoolean(SECTION + "." + ENABLED, DEFAULT_ENABLED),
                title == null ? null : TextColor.PARSE(title),
                content == null ? null : content.stream()
                        .map(TextColor::PARSE)
                        .collect(Collectors.joining("\n")));
    }

    @NotNull
    public InventoryForm withEnabled(boolean enabled) {
        return new InventoryForm(enabled, title, content);
    }

    /**
     * @param function what the title and the content go through, such as a placeholder replacement
     * @return this form with its title and content modified
     */
    @NotNull
    public InventoryForm modify(@NotNull Function<String, String> function) {
        return new InventoryForm(enabled,
                title == null ? null : function.apply(title),
                content == null ? null : function.apply(content));
    }
}

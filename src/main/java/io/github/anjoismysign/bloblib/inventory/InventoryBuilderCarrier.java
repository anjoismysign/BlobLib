package io.github.anjoismysign.bloblib.inventory;

import io.github.anjoismysign.bloblib.domain.Localizable;
import io.github.anjoismysign.bloblib.utility.TextColor;
import io.github.anjoismysign.holoworld.asset.DataAsset;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public record InventoryBuilderCarrier<T extends InventoryButton>(@NotNull String title,
                                                                 int size,
                                                                 @NotNull ButtonManager<T> buttonManager,
                                                                 @Nullable String type,
                                                                 @NotNull String reference,
                                                                 @NotNull String locale,
                                                                 @NotNull String path,
                                                                 boolean dialog,
                                                                 int dialogColumns,
                                                                 boolean form) implements DataAsset, Localizable {
    /**
     * Columns a dialog lays its buttons out in when 'Dialog-Columns' is not set.
     */
    public static final int DEFAULT_DIALOG_COLUMNS = 2;

    /**
     * Builds a carrier that is shown as an inventory, as every carrier was before dialogs.
     */
    public InventoryBuilderCarrier(@NotNull String title,
                                   int size,
                                   @NotNull ButtonManager<T> buttonManager,
                                   @Nullable String type,
                                   @NotNull String reference,
                                   @NotNull String locale,
                                   @NotNull String path) {
        this(title, size, buttonManager, type, reference, locale, path, false, DEFAULT_DIALOG_COLUMNS);
    }

    /**
     * Builds a carrier that is shown to Bedrock players as a form whenever it is shown to Java players as a dialog.
     */
    public InventoryBuilderCarrier(@NotNull String title,
                                   int size,
                                   @NotNull ButtonManager<T> buttonManager,
                                   @Nullable String type,
                                   @NotNull String reference,
                                   @NotNull String locale,
                                   @NotNull String path,
                                   boolean dialog,
                                   int dialogColumns) {
        this(title, size, buttonManager, type, reference, locale, path, dialog, dialogColumns, dialog);
    }

    public InventoryBuilderCarrier {
        if (dialogColumns < 1)
            dialogColumns = DEFAULT_DIALOG_COLUMNS;
    }

    @Override
    @NotNull
    public String identifier() {
        return reference;
    }

    public boolean isMetaInventoryButton() {
        return type != null;
    }

    @NotNull
    public static InventoryBuilderCarrier<InventoryButton> BLOB_FROM_CONFIGURATION_SECTION(
            @NotNull ConfigurationSection configurationSection,
            @NotNull String reference,
            @NotNull String path) {
        Objects.requireNonNull(configurationSection, "'configurationSection' cannot be null!");
        String title = TextColor.PARSE(configurationSection.getString("Title", configurationSection.getName() + ">NOT-SET"));
        int size = configurationSection.getInt("Size", -1);
        if (size < 0 || size % 9 != 0) {
            if (size < 0) {
                size = 54;
                Bukkit.getLogger().info(configurationSection.getName() + "'s Size is smaller than 0.");
                Bukkit.getLogger().info("This was probably due because you never set a Size.");
                Bukkit.getLogger().info("This is not possible in an inventory so it was set");
                Bukkit.getLogger().info("to '54' which is default.");
            } else {
                size = 54;
                Bukkit.getLogger().info(configurationSection.getName() + "'s Size is not a factor of 9.");
                Bukkit.getLogger().info("This is not possible in an inventory so it was set");
                Bukkit.getLogger().info("to '54' which is default.");
            }
        }
        String locale = configurationSection.getString("Locale", "en_us");
        ConfigurationSection buttonsSection = configurationSection
                .getConfigurationSection("Buttons");
        if (buttonsSection == null)
            buttonsSection = configurationSection.createSection("Buttons");
        BlobButtonManager buttonManager = BlobButtonManager
                .fromConfigurationSection(buttonsSection, locale, reference);
        return new InventoryBuilderCarrier<>(title, size, buttonManager,
                null, reference, locale, path,
                isDialog(configurationSection), dialogColumns(configurationSection), isForm(configurationSection));
    }

    public static InventoryBuilderCarrier<MetaInventoryButton> META_FROM_CONFIGURATION_SECTION(
            @NotNull ConfigurationSection configurationSection,
            @NotNull String reference,
            @NotNull String path) {
        Objects.requireNonNull(configurationSection, "'configurationSection' cannot be null!");
        String title = TextColor.PARSE(configurationSection.getString("Title", configurationSection.getName() + ">NOT-SET"));
        int size = configurationSection.getInt("Size", -1);
        if (size < 0 || size % 9 != 0) {
            if (size < 0) {
                size = 54;
                Bukkit.getLogger().info(configurationSection.getName() + "'s Size is smaller than 0.");
                Bukkit.getLogger().info("This was probably due because you never set a Size.");
                Bukkit.getLogger().info("This is not possible in an inventory so it was set");
                Bukkit.getLogger().info("to '54' which is default.");
            } else {
                size = 54;
                Bukkit.getLogger().info(configurationSection.getName() + "'s Size is not a factor of 9.");
                Bukkit.getLogger().info("This is not possible in an inventory so it was set");
                Bukkit.getLogger().info("to '54' which is default.");
            }
        }
        String type = configurationSection.isString("Type")
                ? configurationSection.getString("Type") : "DEFAULT";
        String locale = configurationSection.getString("Locale", "en_us");
        ConfigurationSection buttonsSection = configurationSection
                .getConfigurationSection("Buttons");
        if (buttonsSection == null)
            buttonsSection = configurationSection.createSection("Buttons");
        MetaBlobButtonManager buttonManager = MetaBlobButtonManager
                .fromConfigurationSection(buttonsSection, locale, reference);
        return new InventoryBuilderCarrier<>(title, size, buttonManager,
                type, reference, locale, path,
                isDialog(configurationSection), dialogColumns(configurationSection), isForm(configurationSection));
    }

    public InventoryBuilderCarrier<T> setLocale(@NotNull String locale) {
        Objects.requireNonNull(locale, "'locale' cannot be null!");
        return new InventoryBuilderCarrier<>(title, size, buttonManager, type, reference, locale, path, dialog, dialogColumns, form);
    }

    /**
     * Whether the section asks to be shown as a dialog, through 'Dialog: true'.
     * Anything else, a missing key included, keeps the inventory.
     */
    private static boolean isDialog(@NotNull ConfigurationSection configurationSection) {
        return configurationSection.getBoolean("Dialog", false);
    }

    /**
     * Whether the section asks to be shown to Bedrock players as a Geyser form, through 'Form: true'.
     * If 'Form' is missing, it follows 'Dialog'.
     */
    private static boolean isForm(@NotNull ConfigurationSection configurationSection) {
        return configurationSection.getBoolean("Form", isDialog(configurationSection));
    }

    private static int dialogColumns(@NotNull ConfigurationSection configurationSection) {
        return configurationSection.getInt("Dialog-Columns", DEFAULT_DIALOG_COLUMNS);
    }

}

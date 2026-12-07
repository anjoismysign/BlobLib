package io.github.anjoismysign.bloblib.inventory;

import io.github.anjoismysign.anjo.entities.Result;
import io.github.anjoismysign.bloblib.api.BlobLibInventoryAPI;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class MetaBlobInventory extends SharableInventory<MetaInventoryButton> {
    private final String type;

    public static MetaBlobInventory fromInventoryBuilderCarrier(InventoryBuilderCarrier<MetaInventoryButton> carrier) {
        MetaBlobInventory inventory = new MetaBlobInventory(
                carrier.title(),
                carrier.size(),
                carrier.buttonManager().copy(),
                carrier.type(),
                carrier.reference(),
                carrier.locale(),
                carrier.path());
        inventory.setDialog(carrier.dialog(), carrier.dialogColumns());
        inventory.setForm(carrier.form());
        return inventory;
    }

    @NotNull
    public static MetaBlobInventory ofKeyOrThrow(@NotNull String identifier,
                                                 @Nullable String locale) {
        locale = locale == null ? "en_us" : locale;
        InventoryBuilderCarrier<MetaInventoryButton> carrier = BlobLibInventoryAPI.getInstance()
                .getMetaInventoryBuilderCarrier(identifier, locale);
        Objects.requireNonNull(carrier, "'" + identifier + "' doesn't point to a BlobInventory");

        String title = Objects.requireNonNull(carrier.title(), "title cannot be null");
        MetaBlobInventory inventory = new MetaBlobInventory(
                title,
                carrier.size(),
                carrier.buttonManager().copy(),
                carrier.type(),
                carrier.reference(),
                carrier.locale(),
                carrier.path());
        inventory.setDialog(carrier.dialog(), carrier.dialogColumns());
        inventory.setForm(carrier.form());
        return inventory;
    }

    public MetaBlobInventory(@NotNull String title,
                             int size,
                             @NotNull ButtonManager<MetaInventoryButton> buttonManager,
                             @Nullable String type,
                             @Nullable String reference,
                             @Nullable String locale,
                             @Nullable String path) {
        super(title, size, buttonManager, reference, locale, path);
        this.type = Objects.requireNonNull(type, "'type' cannot be null!");
    }

    public MetaBlobInventory(@NotNull String title, int size,
                             @NotNull ButtonManager<MetaInventoryButton> buttonManager,
                             @NotNull String type) {
        super(title, size, buttonManager);
        this.type = Objects.requireNonNull(type, "'type' cannot be null!");
    }

    @Override
    @NotNull
    public MetaBlobInventory copy() {
        return copyDialogTo(new MetaBlobInventory(
                getTitle(),
                getSize(),
                getButtonManager().copy(),
                getType(),
                getKey(),
                getLocale(),
                getPath()));
    }

    /**
     * Will filter between buttons and will check if they have a valid Meta.
     * First button from this filter to contain the provided slot will be returned
     * as a valid Result. An invalid Result will be returned if no candidate was found.
     *
     * @param slot The slot to check.
     * @return The button that has a valid Meta and contains provided slot.
     */
    @NotNull
    public Result<MetaInventoryButton> belongsToAMetaButton(int slot) {
        MetaInventoryButton metaInventoryButton =
                getKeys().stream().map(this::getButton).filter(MetaInventoryButton::hasMeta)
                        .filter(button -> button.getSlots().contains(slot)).findFirst()
                        .orElse(null);
        return Result.ofNullable(metaInventoryButton);
    }

    @NotNull
    public String getType() {
        return type;
    }
}

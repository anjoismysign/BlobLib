package io.github.anjoismysign.bloblib.inventory;

import io.github.anjoismysign.bloblib.address.PlayerAddress;
import io.github.anjoismysign.bloblib.api.BlobLibInventoryAPI;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class BlobInventory extends SharableInventory<InventoryButton> {

    public static BlobInventory ofInventoryBuilderCarrier(InventoryBuilderCarrier<InventoryButton> carrier) {
        String title = Objects.requireNonNull(carrier.title(), "title cannot be null");
        BlobInventory inventory = new BlobInventory(
                title,
                carrier.size(),
                carrier.buttonManager().copy(),
                carrier.reference(),
                carrier.locale(),
                carrier.path());
        inventory.setDialog(carrier.dialog(), carrier.dialogColumns());
        inventory.setForm(carrier.form());
        return inventory;
    }

    @NotNull
    public static BlobInventory ofKeyOrThrow(@NotNull String identifier,
                                             @Nullable String locale) {
        locale = locale == null ? "en_us" : locale;
        InventoryBuilderCarrier<InventoryButton> carrier = BlobLibInventoryAPI.getInstance()
                .getInventoryBuilderCarrier(identifier, locale);
        Objects.requireNonNull(carrier, "'" + identifier + "' doesn't point to a BlobInventory");

        String title = Objects.requireNonNull(carrier.title(), "title cannot be null");
        BlobInventory inventory = new BlobInventory(
                title,
                carrier.size(),
                carrier.buttonManager().copy(),
                carrier.reference(),
                carrier.locale(),
                carrier.path());
        inventory.setDialog(carrier.dialog(), carrier.dialogColumns());
        inventory.setForm(carrier.form());
        return inventory;
    }

    @NotNull
    public static BlobInventory ofKeyAddressOrThrow(@NotNull String key,
                                                    @NotNull PlayerAddress address) {
        Objects.requireNonNull(address, "'address' cannot be null");
        @Nullable Player player = address.look();
        Objects.requireNonNull(player, "'address' must point to a valid Player");
        return ofKeyOrThrow(key, player.getLocale());
    }

    public BlobInventory(@NotNull String title,
                         int size,
                         @NotNull ButtonManager<InventoryButton> buttonManager,
                         @Nullable String reference,
                         @Nullable String locale,
                         @Nullable String path) {
        super(title, size, buttonManager, reference, locale, path);
    }

    public BlobInventory(@NotNull String title,
                         int size,
                         @NotNull ButtonManager<InventoryButton> buttonManager) {
        super(title, size, buttonManager);
    }

    @Override
    @NotNull
    public BlobInventory copy() {
        return copyDialogTo(new BlobInventory(
                getTitle(),
                getSize(),
                getButtonManager().copy(),
                getKey(),
                getLocale(),
                getPath()));
    }
}

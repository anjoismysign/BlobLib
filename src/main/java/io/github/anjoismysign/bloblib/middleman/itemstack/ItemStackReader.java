package io.github.anjoismysign.bloblib.middleman.itemstack;

import com.destroystokyo.paper.profile.ProfileProperty;
import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemsadder.ItemsAdderMiddleman;
import io.github.anjoismysign.bloblib.middleman.itemstack.component.ComponentParserRegistry;
import io.github.anjoismysign.bloblib.middleman.librearmors.LibreArmorsMiddleman;
import io.github.anjoismysign.bloblib.weaponmechanics.WeaponInfoDisplay;
import io.github.anjoismysign.bloblib.weaponmechanics.WeaponMechanicsMiddleman;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public class ItemStackReader {

    public static ResolvableProfile resolvableProfile(@NotNull String url){
        var json = "{\"textures\":{\"SKIN\":{\"url\":\"%s\"}}}".formatted(url);
        var base64 = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return ResolvableProfile.resolvableProfile()
                .addProperty(new ProfileProperty("textures", base64))
                .build();
    }

    @Deprecated
    public static ItemStackBuilder READ_OR_FAIL_FAST(ConfigurationSection section) {
        return ItemStackBuilder.build(OMNI_STACK(section, null).getCopy());
    }

    /**
     * Creates an OmniStack.
     * It supports using multiple item providers: {@code Material} is a Material name,
     * {@code HEAD-<texture url>}, {@code WM-<weapon title>} (WeaponMechanics),
     * {@code IA-<namespaced id>} (ItemsAdder) or {@code LA-<piece id>} (LibreArmors,
     * such as {@code LA-example_knight_chestplate}). Material and text fields are
     * read here; every data component is read by the parsers registered in
     * {@link ComponentParserRegistry}.
     *
     * @param section    The ConfigurationSection to read the OmniStack from
     * @param identifier An optional TranslatableItem identifier in case it is linked to a TranslatableItem
     * @return The OmniStack
     */
    @NotNull
    public static OmniStack OMNI_STACK(@NotNull ConfigurationSection section,
                                       @Nullable String identifier) {
        boolean isMiniMessage = section.getBoolean("minimessage", false);
        @Nullable List<String> readLore = section.isList("Lore") ? section.getStringList("Lore") : null;
        @Nullable String readDisplayName = section.getString("DisplayName", null);
        @Nullable String readItemName = section.getString("ItemName", null);
        @Nullable String inputMaterial = section.getString("Material");
        Objects.requireNonNull(inputMaterial, "'Material' is not set");
        final Supplier<ItemStack> stackSupplier;
        if (!inputMaterial.startsWith("HEAD-")
                && !inputMaterial.startsWith("WM-")
                && !inputMaterial.startsWith("IA-")
                && !inputMaterial.startsWith("LA-")) {
            Material material = Material.getMaterial(inputMaterial);
            if (material == null)
                throw new ConfigurationFieldException("'" + inputMaterial + "' is not a valid material");
            stackSupplier = () -> new ItemStack(material);
        } else if (inputMaterial.startsWith("HEAD-")) {
            ItemStackBuilder builder = ItemStackBuilder.build(Material.PLAYER_HEAD);
            String url = inputMaterial.substring(5);
            builder.resolvableProfile(resolvableProfile(url));
            stackSupplier = builder::build;
        } else if (inputMaterial.startsWith("LA-")) {
            String pieceId = inputMaterial.substring(3);
            stackSupplier = () -> LibreArmorsMiddleman.getInstance().itemStackOfPiece(pieceId);
        } else if (inputMaterial.startsWith("WM-")) {
            String weaponTitle = inputMaterial.substring(3);
            if (identifier != null) {
                WeaponInfoDisplay.INSTANCE.map(weaponTitle, identifier);
            }
            stackSupplier = () -> WeaponMechanicsMiddleman.getInstance().generateWeapon(weaponTitle);
        } else {
            String namespacedId = inputMaterial.substring(3);
            stackSupplier = () -> ItemsAdderMiddleman.getInstance().itemStackOfCustomStack(namespacedId);
        }
        final Consumer<ItemStackBuilder> builderConsumer = builder -> ComponentParserRegistry.apply(section, builder);
        ItemForm readForm = ItemForm.read(section);
        return new OmniStack(stackSupplier, builderConsumer, identifier, isMiniMessage, readLore, readDisplayName, readItemName, readForm);
    }

    public static Color parseColor(String color) {
        String[] input = color.split(",");
        if (input.length != 3) {
            throw new IllegalArgumentException("Color " + color + " is not a valid color.");
        }
        try {
            int r = Integer.parseInt(input[0]);
            int g = Integer.parseInt(input[1]);
            int b = Integer.parseInt(input[2]);
            return Color.fromRGB(r, g, b);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Color " + color + " is not a valid color.");
        }
    }

    public static String parse(Color color) {
        return color.getRed() + "," + color.getGreen() + "," + color.getBlue();
    }
}

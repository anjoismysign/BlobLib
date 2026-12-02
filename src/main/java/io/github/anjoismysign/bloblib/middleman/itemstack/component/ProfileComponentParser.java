package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import com.destroystokyo.paper.profile.ProfileProperty;
import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.profile.PlayerTextures;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * {@code minecraft:profile}: player profile and skin textures, used by player
 * heads and mannequins. Overrides the profile set by a {@code HEAD-} material.
 * <ul>
 *     <li>A plain string is a player name, resolved dynamically.</li>
 *     <li>{@code Name}: player name (0 to 16 printable characters).</li>
 *     <li>{@code Id}: player UUID.</li>
 *     <li>{@code Properties}: section of properties, each with {@code Value}
 *     (base64 texture json), optional {@code Signature}, and {@code Name}
 *     (defaults to {@code textures}).</li>
 *     <li>{@code Texture}, {@code Cape}, {@code Elytra}: resource pack texture ids.</li>
 *     <li>{@code Model}: WIDE (or CLASSIC) or SLIM.</li>
 * </ul>
 * <pre>{@code
 * Profile: "Notch"
 *
 * Profile:
 *   Properties:
 *     Skin:
 *       Value: "eyJ0ZXh0dXJlcyI6..."
 *   Texture: "mypack:entity/player/knight"
 *   Model: SLIM
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class ProfileComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isString("Profile")) {
            builder.resolvableProfile(ResolvableProfile.resolvableProfile().name(section.getString("Profile")).build());
            return;
        }
        ConfigurationSection profileSection = section.getConfigurationSection("Profile");
        if (profileSection == null)
            return;
        ResolvableProfile.Builder profile = ResolvableProfile.resolvableProfile();
        @Nullable String name = profileSection.getString("Name");
        if (name != null)
            profile.name(name);
        @Nullable String id = profileSection.getString("Id");
        if (id != null) {
            try {
                profile.uuid(UUID.fromString(id));
            } catch (IllegalArgumentException exception) {
                throw new ConfigurationFieldException("'Profile.Id' is not a valid UUID: " + id);
            }
        }
        ConfigurationSection propertiesSection = profileSection.getConfigurationSection("Properties");
        if (propertiesSection != null) {
            for (String key : propertiesSection.getKeys(false)) {
                ConfigurationSection propertySection = propertiesSection.getConfigurationSection(key);
                if (propertySection == null)
                    continue;
                @Nullable String value = propertySection.getString("Value");
                if (value == null)
                    throw new ConfigurationFieldException("'Profile.Properties." + key + ".Value' is not set");
                profile.addProperty(new ProfileProperty(propertySection.getString("Name", "textures"), value,
                        propertySection.getString("Signature")));
            }
        }
        @Nullable Key texture = ParserSupport.getKey(profileSection, "Texture");
        @Nullable Key cape = ParserSupport.getKey(profileSection, "Cape");
        @Nullable Key elytra = ParserSupport.getKey(profileSection, "Elytra");
        @Nullable String model = profileSection.getString("Model");
        if (texture != null || cape != null || elytra != null || model != null) {
            profile.skinPatch(patch -> {
                patch.body(texture);
                patch.cape(cape);
                patch.elytra(elytra);
                if (model != null)
                    patch.model(model.equalsIgnoreCase("wide")
                            ? PlayerTextures.SkinModel.CLASSIC
                            : ParserSupport.enumValue(PlayerTextures.SkinModel.class, model, "Profile.Model"));
            });
        }
        builder.resolvableProfile(profile.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var profile = WriterSupport.data(itemStack, DataComponentTypes.PROFILE);
        if (profile == null)
            return;
        ConfigurationSection profileSection = section.createSection("Profile");
        if (profile.name() != null)
            profileSection.set("Name", profile.name());
        if (profile.uuid() != null)
            profileSection.set("Id", profile.uuid().toString());
        if (!profile.properties().isEmpty()) {
            ConfigurationSection propertiesSection = profileSection.createSection("Properties");
            int index = 1;
            for (ProfileProperty property : profile.properties()) {
                ConfigurationSection propertySection = propertiesSection.createSection(String.valueOf(index++));
                propertySection.set("Name", property.getName());
                propertySection.set("Value", property.getValue());
                if (property.getSignature() != null)
                    propertySection.set("Signature", property.getSignature());
            }
        }
        ResolvableProfile.SkinPatch patch = profile.skinPatch();
        WriterSupport.setKey(profileSection, "Texture", patch.body());
        WriterSupport.setKey(profileSection, "Cape", patch.cape());
        WriterSupport.setKey(profileSection, "Elytra", patch.elytra());
        if (patch.model() != null)
            profileSection.set("Model", patch.model().name());
    }
}

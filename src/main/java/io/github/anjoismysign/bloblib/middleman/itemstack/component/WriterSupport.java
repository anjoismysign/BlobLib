package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackWriter;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.item.consumable.ConsumeEffect;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import io.papermc.paper.registry.tag.Tag;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Value writers shared by {@link ComponentParser#write}, the inverse of
 * {@link ParserSupport}: every value is written in a spelling its parser reads back.
 */
@SuppressWarnings("UnstableApiUsage")
public final class WriterSupport {

    private WriterSupport() {
    }

    /**
     * @return the value of {@code type} if {@code itemStack} sets it apart from the
     * default of its item type, or {@code null} if it keeps the default or removes it
     */
    @Nullable
    public static <T> T data(@NotNull ItemStack itemStack,
                             @NotNull DataComponentType.Valued<T> type) {
        if (!itemStack.isDataOverridden(type))
            return null;
        return itemStack.getData(type);
    }

    /**
     * @return whether {@code itemStack} adds the non-valued {@code type} on top of
     * the default of its item type
     */
    public static boolean has(@NotNull ItemStack itemStack,
                              @NotNull DataComponentType.NonValued type) {
        return itemStack.isDataOverridden(type) && itemStack.hasData(type);
    }

    /**
     * @return the namespaced id, such as {@code "minecraft:stone"}
     */
    @NotNull
    public static String key(@NotNull Key key) {
        return key.asString();
    }

    /**
     * Sets {@code path} to the namespaced id of {@code key}, if not null.
     */
    public static void setKey(@NotNull ConfigurationSection section,
                              @NotNull String path,
                              @Nullable Key key) {
        if (key != null)
            section.set(path, key(key));
    }

    /**
     * @return the namespaced id of a registry entry
     */
    @NotNull
    public static <T extends Keyed> String id(@NotNull RegistryKey<T> registryKey,
                                              @NotNull T value) {
        @Nullable NamespacedKey key = RegistryAccess.registryAccess().getRegistry(registryKey).getKey(value);
        return key != null ? key.asString() : value.key().asString();
    }

    /**
     * @return a data component id, such as {@code "minecraft:lore"}
     */
    @NotNull
    public static String id(@NotNull DataComponentType type) {
        return type.getKey().asString();
    }

    /**
     * @return whether the set is a registry tag rather than a list of ids
     */
    public static boolean isTag(@NotNull RegistryKeySet<?> set) {
        return set instanceof Tag<?>;
    }

    /**
     * @return the tag as {@code "#namespace:id"}, or {@code null} if the set is not a tag
     */
    @Nullable
    public static String tag(@NotNull RegistryKeySet<?> set) {
        if (set instanceof Tag<?> tag)
            return "#" + tag.tagKey().key().asString();
        return null;
    }

    /**
     * Turns a set of registry entries into what {@link ParserSupport#getKeySet} reads:
     * a {@code "#tag"} string, or a list of ids.
     */
    @NotNull
    public static Object keySet(@NotNull RegistryKeySet<?> set) {
        @Nullable String tag = tag(set);
        if (tag != null)
            return tag;
        List<String> ids = new ArrayList<>();
        for (TypedKey<?> typedKey : set.values()) {
            ids.add(typedKey.key().asString());
        }
        return ids;
    }

    /**
     * @return the color as {@code "#RRGGBB"}
     */
    @NotNull
    public static String color(@NotNull Color color) {
        return String.format("#%06X", color.asRGB());
    }

    /**
     * @return the colors as {@code "#RRGGBB"} strings
     */
    @NotNull
    public static List<String> colors(@NotNull Collection<Color> colors) {
        return colors.stream().map(WriterSupport::color).toList();
    }

    /**
     * Serializes a text component in {@code format}, so {@link ParserSupport#text}
     * and {@link io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackReader}
     * read it back. For {@link TextFormat#MINI_MESSAGE} the item section is marked
     * {@code minimessage: true}.
     *
     * @param itemSection the item section that owns the text
     * @param format      how the text is written
     * @param component   the text
     * @return the serialized text
     */
    @NotNull
    public static String text(@NotNull ConfigurationSection itemSection,
                              @NotNull TextFormat format,
                              @NotNull Component component) {
        if (format.isMiniMessage())
            itemSection.set("minimessage", true);
        return format.serialize(component);
    }

    /**
     * @return a potion effect as {@code "namespace:effect duration amplifier ambient particles icon"},
     * read by {@link ConsumeEffectReader#potionEffect}
     */
    @NotNull
    public static String potionEffect(@NotNull PotionEffect effect) {
        return id(RegistryKey.MOB_EFFECT, effect.getType()) + " "
                + effect.getDuration() + " "
                + effect.getAmplifier() + " "
                + effect.isAmbient() + " "
                + effect.hasParticles() + " "
                + effect.hasIcon();
    }

    /**
     * Writes a nested item, read by {@link ParserSupport#getItem}: a material name
     * when the item is plain, or a full item section otherwise.
     */
    public static void item(@NotNull ConfigurationSection section,
                            @NotNull String path,
                            @NotNull ItemStack itemStack,
                            @NotNull TextFormat format) {
        MemoryConfiguration written = new MemoryConfiguration();
        ItemStackWriter.write(itemStack, written, format);
        Set<String> keys = written.getKeys(false);
        if (keys.size() == 1 && keys.contains("Material")) {
            section.set(path, written.getString("Material"));
            return;
        }
        ConfigurationSection itemSection = section.createSection(path);
        for (String key : keys) {
            itemSection.set(key, written.get(key));
        }
    }

    /**
     * Writes a list of nested items, read by {@link ParserSupport#getItems}, as a
     * section whose children are numbered from 1. Empty items are skipped.
     */
    public static void items(@NotNull ConfigurationSection section,
                             @NotNull String path,
                             @NotNull List<ItemStack> items,
                             @NotNull TextFormat format) {
        ConfigurationSection itemsSection = section.createSection(path);
        int index = 1;
        for (ItemStack item : items) {
            if (item == null || item.isEmpty())
                continue;
            item(itemsSection, String.valueOf(index++), item, format);
        }
    }

    /**
     * Writes consume effects, read by {@link ConsumeEffectReader#read}, as a
     * section whose children are numbered from 1.
     */
    public static void consumeEffects(@NotNull ConfigurationSection section,
                                      @NotNull String path,
                                      @NotNull List<ConsumeEffect> effects) {
        if (effects.isEmpty())
            return;
        ConfigurationSection effectsSection = section.createSection(path);
        int index = 1;
        for (ConsumeEffect effect : effects) {
            ConfigurationSection effectSection = effectsSection.createSection(String.valueOf(index++));
            switch (effect) {
                case ConsumeEffect.ApplyStatusEffects apply -> {
                    effectSection.set("Type", "APPLY_STATUS_EFFECTS");
                    effectSection.set("Probability", (double) apply.probability());
                    effectSection.set("Effects", apply.effects().stream().map(WriterSupport::potionEffect).toList());
                }
                case ConsumeEffect.RemoveStatusEffects remove -> {
                    effectSection.set("Type", "REMOVE_STATUS_EFFECTS");
                    effectSection.set("Effects", keySet(remove.removeEffects()));
                }
                case ConsumeEffect.ClearAllStatusEffects ignored -> effectSection.set("Type", "CLEAR_ALL_STATUS_EFFECTS");
                case ConsumeEffect.PlaySound sound -> {
                    effectSection.set("Type", "PLAY_SOUND");
                    effectSection.set("Sound", key(sound.sound()));
                }
                case ConsumeEffect.TeleportRandomly teleport -> {
                    effectSection.set("Type", "TELEPORT_RANDOMLY");
                    effectSection.set("Diameter", (double) teleport.diameter());
                    effectSection.set("DirectionalParticles", teleport.directionalParticles());
                }
                default -> effectsSection.set(effectSection.getName(), null);
            }
        }
    }
}

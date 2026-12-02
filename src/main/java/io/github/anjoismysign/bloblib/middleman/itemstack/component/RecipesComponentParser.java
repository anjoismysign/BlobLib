package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:recipes}: recipes unlocked when this knowledge book is used.
 * <pre>{@code
 * Recipes:
 *   - "minecraft:end_crystal"
 *   - "minecraft:blast_furnace"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class RecipesComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (!section.isList("Recipes"))
            return;
        List<Key> recipes = new ArrayList<>();
        for (String recipe : section.getStringList("Recipes")) {
            recipes.add(ParserSupport.key(recipe, "Recipes"));
        }
        builder.data(DataComponentTypes.RECIPES, recipes);
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var v = WriterSupport.data(itemStack, DataComponentTypes.RECIPES);
        if (v != null)
            section.set("Recipes", v.stream().map(WriterSupport::key).toList());
    }
}

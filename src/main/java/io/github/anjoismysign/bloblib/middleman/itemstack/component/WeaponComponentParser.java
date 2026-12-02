package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Weapon;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:weapon}: the item takes durability damage per attack.
 * {@code ItemDamagePerAttack} (1), {@code DisableBlockingForSeconds} (0).
 * {@code true} uses the defaults.
 * <pre>{@code
 * Weapon:
 *   ItemDamagePerAttack: 2
 *   DisableBlockingForSeconds: 5
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class WeaponComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isBoolean("Weapon")) {
            if (section.getBoolean("Weapon"))
                builder.data(DataComponentTypes.WEAPON, Weapon.weapon().build());
            return;
        }
        ConfigurationSection weaponSection = section.getConfigurationSection("Weapon");
        if (weaponSection == null)
            return;
        Weapon.Builder weapon = Weapon.weapon();
        ParserSupport.readInt(weaponSection, "ItemDamagePerAttack", weapon::itemDamagePerAttack);
        ParserSupport.readFloat(weaponSection, "DisableBlockingForSeconds", weapon::disableBlockingForSeconds);
        builder.data(DataComponentTypes.WEAPON, weapon.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var weapon = WriterSupport.data(itemStack, DataComponentTypes.WEAPON);
        if (weapon == null)
            return;
        ConfigurationSection weaponSection = section.createSection("Weapon");
        weaponSection.set("ItemDamagePerAttack", weapon.itemDamagePerAttack());
        weaponSection.set("DisableBlockingForSeconds", (double) weapon.disableBlockingForSeconds());
    }
}

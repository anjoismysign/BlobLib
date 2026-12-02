package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.PiercingWeapon;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code minecraft:piercing_weapon}: melee attacks hit every entity along a ray.
 * {@code DealsKnockback} defaults to true, {@code Dismounts} to false;
 * {@code Sound} and {@code HitSound} are sound event ids. {@code true} uses the defaults.
 * <pre>{@code
 * PiercingWeapon:
 *   DealsKnockback: true
 *   Dismounts: false
 *   Sound: "minecraft:entity.blaze.hurt"
 *   HitSound: "minecraft:entity.lightning_bolt.impact"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class PiercingWeaponComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        if (section.isBoolean("PiercingWeapon")) {
            if (section.getBoolean("PiercingWeapon"))
                builder.data(DataComponentTypes.PIERCING_WEAPON, PiercingWeapon.piercingWeapon().build());
            return;
        }
        ConfigurationSection weaponSection = section.getConfigurationSection("PiercingWeapon");
        if (weaponSection == null)
            return;
        PiercingWeapon.Builder weapon = PiercingWeapon.piercingWeapon();
        ParserSupport.readBoolean(weaponSection, "DealsKnockback", weapon::dealsKnockback);
        ParserSupport.readBoolean(weaponSection, "Dismounts", weapon::dismounts);
        ParserSupport.readKey(weaponSection, "Sound", weapon::sound);
        ParserSupport.readKey(weaponSection, "HitSound", weapon::hitSound);
        builder.data(DataComponentTypes.PIERCING_WEAPON, weapon.build());
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var weapon = WriterSupport.data(itemStack, DataComponentTypes.PIERCING_WEAPON);
        if (weapon == null)
            return;
        ConfigurationSection weaponSection = section.createSection("PiercingWeapon");
        weaponSection.set("DealsKnockback", weapon.dealsKnockback());
        weaponSection.set("Dismounts", weapon.dismounts());
        WriterSupport.setKey(weaponSection, "Sound", weapon.sound());
        WriterSupport.setKey(weaponSection, "HitSound", weapon.hitSound());
    }
}

package io.github.anjoismysign.bloblib.middleman.itemstack.component;

import io.github.anjoismysign.bloblib.exception.ConfigurationFieldException;
import io.github.anjoismysign.bloblib.middleman.itemstack.ItemStackBuilder;
import io.github.anjoismysign.bloblib.middleman.itemstack.TextFormat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.KineticWeapon;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.bukkit.inventory.ItemStack;

/**
 * {@code minecraft:kinetic_weapon}: charge attack that deals damage along a ray
 * while the item is used, based on relative speed.
 * <ul>
 *     <li>{@code ContactCooldownTicks}, {@code DelayTicks} (0).</li>
 *     <li>{@code DamageConditions}, {@code DismountConditions},
 *     {@code KnockbackConditions}: each with {@code MaxDurationTicks} (required),
 *     {@code MinSpeed} and {@code MinRelativeSpeed} (0).</li>
 *     <li>{@code ForwardMovement} (0.0), {@code DamageMultiplier} (1.0).</li>
 *     <li>{@code Sound}, {@code HitSound}: sound event ids.</li>
 * </ul>
 * <pre>{@code
 * KineticWeapon:
 *   DelayTicks: 20
 *   DamageConditions:
 *     MaxDurationTicks: 120
 *   KnockbackConditions:
 *     MaxDurationTicks: 80
 *   DismountConditions:
 *     MaxDurationTicks: 40
 *     MinSpeed: 2.0
 *   Sound: "minecraft:item.spear.use"
 *   HitSound: "minecraft:block.amethyst_block.hit"
 * }</pre>
 */
@SuppressWarnings({"PatternValidation", "UnstableApiUsage"})
public final class KineticWeaponComponentParser implements ComponentParser {
    @Override
    public void parse(@NotNull ConfigurationSection section,
                      @NotNull ItemStackBuilder builder) {
        ConfigurationSection weaponSection = section.getConfigurationSection("KineticWeapon");
        if (weaponSection == null)
            return;
        KineticWeapon.Builder weapon = KineticWeapon.kineticWeapon();
        ParserSupport.readInt(weaponSection, "ContactCooldownTicks", weapon::contactCooldownTicks);
        ParserSupport.readInt(weaponSection, "DelayTicks", weapon::delayTicks);
        @Nullable KineticWeapon.Condition damage = condition(weaponSection, "DamageConditions");
        if (damage != null)
            weapon.damageConditions(damage);
        @Nullable KineticWeapon.Condition dismount = condition(weaponSection, "DismountConditions");
        if (dismount != null)
            weapon.dismountConditions(dismount);
        @Nullable KineticWeapon.Condition knockback = condition(weaponSection, "KnockbackConditions");
        if (knockback != null)
            weapon.knockbackConditions(knockback);
        ParserSupport.readFloat(weaponSection, "ForwardMovement", weapon::forwardMovement);
        ParserSupport.readFloat(weaponSection, "DamageMultiplier", weapon::damageMultiplier);
        ParserSupport.readKey(weaponSection, "Sound", weapon::sound);
        ParserSupport.readKey(weaponSection, "HitSound", weapon::hitSound);
        builder.data(DataComponentTypes.KINETIC_WEAPON, weapon.build());
    }

    @Nullable
    private static KineticWeapon.Condition condition(@NotNull ConfigurationSection weaponSection,
                                                     @NotNull String path) {
        ConfigurationSection conditionSection = weaponSection.getConfigurationSection(path);
        if (conditionSection == null)
            return null;
        @Nullable Integer maxDurationTicks = ParserSupport.getInt(conditionSection, "MaxDurationTicks");
        if (maxDurationTicks == null)
            throw new ConfigurationFieldException("'KineticWeapon." + path + ".MaxDurationTicks' is not set");
        @Nullable Float minSpeed = ParserSupport.getFloat(conditionSection, "MinSpeed");
        @Nullable Float minRelativeSpeed = ParserSupport.getFloat(conditionSection, "MinRelativeSpeed");
        return KineticWeapon.condition(maxDurationTicks,
                minSpeed == null ? 0F : minSpeed,
                minRelativeSpeed == null ? 0F : minRelativeSpeed);
    }

    @Override
    public void write(@NotNull ItemStack itemStack,
                      @NotNull ConfigurationSection section,
                      @NotNull TextFormat format) {
        @Nullable var weapon = WriterSupport.data(itemStack, DataComponentTypes.KINETIC_WEAPON);
        if (weapon == null)
            return;
        ConfigurationSection weaponSection = section.createSection("KineticWeapon");
        weaponSection.set("ContactCooldownTicks", weapon.contactCooldownTicks());
        weaponSection.set("DelayTicks", weapon.delayTicks());
        writeCondition(weaponSection, "DamageConditions", weapon.damageConditions());
        writeCondition(weaponSection, "DismountConditions", weapon.dismountConditions());
        writeCondition(weaponSection, "KnockbackConditions", weapon.knockbackConditions());
        weaponSection.set("ForwardMovement", (double) weapon.forwardMovement());
        weaponSection.set("DamageMultiplier", (double) weapon.damageMultiplier());
        WriterSupport.setKey(weaponSection, "Sound", weapon.sound());
        WriterSupport.setKey(weaponSection, "HitSound", weapon.hitSound());
    }

    private static void writeCondition(@NotNull ConfigurationSection weaponSection,
                                       @NotNull String path,
                                       @Nullable KineticWeapon.Condition condition) {
        if (condition == null)
            return;
        ConfigurationSection conditionSection = weaponSection.createSection(path);
        conditionSection.set("MaxDurationTicks", condition.maxDurationTicks());
        conditionSection.set("MinSpeed", (double) condition.minSpeed());
        conditionSection.set("MinRelativeSpeed", (double) condition.minRelativeSpeed());
    }
}

package net.sevenstars.middleearth.enchantments;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

public class FirstStrike {
    private static final float HEALTH_FRACTION_THRESHOLD = 0.9f;
    private static final float DAMAGE_MULTIPLIER = 1.5f;

    public static float modifyDamage(LivingEntity attacker, Entity target, float damage) {
        boolean strikes = EnchantmentsME.getLevel(attacker.getEntityWorld(), EnchantmentsME.FIRST_STRIKE, attacker.getMainHandStack()) > 0
                && target instanceof LivingEntity livingTarget
                && livingTarget.getHealth() / livingTarget.getMaxHealth() > HEALTH_FRACTION_THRESHOLD;
        return strikes ? damage * DAMAGE_MULTIPLIER : damage;
    }
}

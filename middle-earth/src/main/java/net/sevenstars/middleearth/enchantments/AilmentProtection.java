package net.sevenstars.middleearth.enchantments;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;

import java.util.List;

public class AilmentProtection {
    private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final float REDUCTION_PER_LEVEL = 0.08f;
    private static final float MAX_REDUCTION = 0.8f;

    public static StatusEffectInstance shorten(LivingEntity entity, StatusEffectInstance effect) {
        if (effect.getEffectType().value().getCategory() != StatusEffectCategory.HARMFUL) {
            return effect;
        }
        int level = 0;
        for (EquipmentSlot slot : ARMOR) {
            level += EnchantmentsME.getLevel(entity.getEntityWorld(), EnchantmentsME.AILMENT_PROTECTION, entity.getEquippedStack(slot));
        }
        return level == 0 ? effect : effect.withScaledDuration(1 - Math.min(MAX_REDUCTION, REDUCTION_PER_LEVEL * level));
    }
}

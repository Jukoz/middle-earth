package net.sevenstars.middleearth.features.entjars;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

/**
 * Ent-grown: a tenth taller on top of the drinker's own height, but never past the tallest a player may stand
 * (1.95 blocks), so doorways still fit. The modifier is sized against the current base scale and removed with the effect.
 */
public class EntGrownEffect extends StatusEffect {
    static final Identifier MODIFIER = MiddleEarth.id("effect.ent_grown");
    private static final double GROWTH = 0.10;
    private static final double MAX_SCALE = 1.95 / 1.8;

    EntGrownEffect() {
        super(StatusEffectCategory.BENEFICIAL, 0x8FAE4A);
        addAttributeModifier(EntityAttributes.SCALE, MODIFIER, 0.0, EntityAttributeModifier.Operation.ADD_VALUE);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return duration % 5 == 0;
    }

    @Override
    public boolean applyUpdateEffect(ServerWorld world, LivingEntity entity, int amplifier) {
        EntityAttributeInstance scale = entity.getAttributeInstance(EntityAttributes.SCALE);
        if (scale == null) return true;
        double base = scale.getBaseValue();
        double amount = Math.max(0, Math.min(base * (1 + GROWTH), MAX_SCALE) - base);
        EntityAttributeModifier current = scale.getModifier(MODIFIER);
        if (current == null || Math.abs(current.value() - amount) > 1e-4)
            scale.updateModifier(new EntityAttributeModifier(MODIFIER, amount, EntityAttributeModifier.Operation.ADD_VALUE));
        return true;
    }
}

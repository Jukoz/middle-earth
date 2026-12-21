package net.sevenstars.middleearth.features.deepcreatures;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;

// The frear's hiss: weakness and mining fatigue in one, a level per second of hiss. Milk clears it, and so does
// standing in bright light.
public class DreadEffect extends StatusEffect {
    private static final int CLEARING_LIGHT = 10;

    public DreadEffect(StatusEffectCategory category, int color) {
        super(category, color);
        addAttributeModifier(EntityAttributes.ATTACK_DAMAGE, MiddleEarth.id("effect.dread.damage"), -3.0, EntityAttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(EntityAttributes.BLOCK_BREAK_SPEED, MiddleEarth.id("effect.dread.mining"), -0.25, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(EntityAttributes.ATTACK_SPEED, MiddleEarth.id("effect.dread.speed"), -0.1, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return duration % 10 == 0;
    }

    @Override
    public boolean applyUpdateEffect(ServerWorld world, LivingEntity entity, int amplifier) {
        return Deep.blockLight(world, BlockPos.ofFloored(entity.getEyePos())) < CLEARING_LIGHT;
    }
}

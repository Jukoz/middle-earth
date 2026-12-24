package net.sevenstars.middleearth.features.drinks;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.server.world.ServerWorld;

/** Warmed through: frost lets go at once, and powder snow can't take hold while it lasts. Nothing more. */
public class WarmedEffect extends StatusEffect {
    WarmedEffect() {
        super(StatusEffectCategory.BENEFICIAL, 0xC8643C);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyUpdateEffect(ServerWorld world, LivingEntity entity, int amplifier) {
        if (entity.getFrozenTicks() > 0) entity.setFrozenTicks(0);
        return true;
    }
}

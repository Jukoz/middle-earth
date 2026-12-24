package net.sevenstars.middleearth.features.remedies;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.server.world.ServerWorld;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Mending Wounds: half a heart every four seconds per level, but only once the wearer has gone five seconds unhurt, so a
 * bound wound heals between fights and not in the middle of one.
 */
public class MendingWoundsEffect extends StatusEffect {
    private static final int EVERY = 80;
    private static final int CALM = 100;
    private static final Map<LivingEntity, Long> LAST_HURT = new WeakHashMap<>();

    MendingWoundsEffect() {
        super(StatusEffectCategory.BENEFICIAL, 0xC9B38A);
    }

    static synchronized void hurt(LivingEntity entity) {
        LAST_HURT.put(entity, entity.getEntityWorld().getTime());
    }

    private static synchronized boolean calm(LivingEntity entity) {
        Long last = LAST_HURT.get(entity);
        return last == null || entity.getEntityWorld().getTime() - last >= CALM;
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return duration % EVERY == 0;
    }

    @Override
    public boolean applyUpdateEffect(ServerWorld world, LivingEntity entity, int amplifier) {
        if (calm(entity) && entity.getHealth() < entity.getMaxHealth()) entity.heal(amplifier + 1);
        return true;
    }
}

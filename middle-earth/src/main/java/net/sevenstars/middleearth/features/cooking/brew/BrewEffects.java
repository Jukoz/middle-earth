package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.MiddleEarth;

/**
 * Merry: a little luck per level from a good drink; from level 2 the view sways a little (see BrewClient).
 * Churning Gut: orc grog's aftermath, which turns into a spell of nausea as it runs out.
 */
public class BrewEffects {
    public static final RegistryEntry<StatusEffect> MERRY = Registry.registerReference(Registries.STATUS_EFFECT, MiddleEarth.id("merry"),
        new Merry().addAttributeModifier(EntityAttributes.LUCK, MiddleEarth.id("effect.merry"), 1.0, EntityAttributeModifier.Operation.ADD_VALUE));

    public static final RegistryEntry<StatusEffect> CHURNING_GUT = Registry.registerReference(Registries.STATUS_EFFECT,
        MiddleEarth.id("churning_gut"), new ChurningGut());

    private static final int NAUSEA_TICKS = 160;

    private static class ChurningGut extends StatusEffect {
        ChurningGut() {
            super(StatusEffectCategory.HARMFUL, 0x6B7A2E);
        }

        @Override
        public boolean canApplyUpdateEffect(int duration, int amplifier) {
            return duration == 1;
        }

        @Override
        public boolean applyUpdateEffect(ServerWorld world, LivingEntity entity, int amplifier) {
            entity.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, NAUSEA_TICKS, 0));
            return true;
        }
    }

    private static class Merry extends StatusEffect {
        Merry() {
            super(StatusEffectCategory.BENEFICIAL, 0xE8A33A);
        }
    }
}

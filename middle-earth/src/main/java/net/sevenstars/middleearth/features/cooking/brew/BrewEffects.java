package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.sevenstars.middleearth.MiddleEarth;

/** Merry: a little luck per level from a good drink; from level 2 the view sways a little (see BrewClient). */
public class BrewEffects {
    public static final RegistryEntry<StatusEffect> MERRY = Registry.registerReference(Registries.STATUS_EFFECT, MiddleEarth.id("merry"),
        new Merry().addAttributeModifier(EntityAttributes.LUCK, MiddleEarth.id("effect.merry"), 1.0, EntityAttributeModifier.Operation.ADD_VALUE));

    private static class Merry extends StatusEffect {
        Merry() {
            super(StatusEffectCategory.BENEFICIAL, 0xE8A33A);
        }
    }
}

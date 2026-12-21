package net.sevenstars.middleearth.entity.beasts.warg;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.item.EquipmentItemsME;

// The Gaurhoth pelt set: worn whole (jerkin, leggings, boots) it quickens the step a little, and in Taur-nu-Fuin the
// wolves, wargs and werewolves take the wearer for one of their own until struck or come nose to nose.
public final class GaurhothPelt {
    private static final EntityAttributeModifier SPEED = new EntityAttributeModifier(
            MiddleEarth.id("gaurhoth_pelt_set"), 0.05, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private static final double SNIFF_RANGE = 3;

    private GaurhothPelt() {
    }

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(GaurhothPelt::tick);
    }

    public static boolean wearsFullSet(LivingEntity entity) {
        return entity.getEquippedStack(EquipmentSlot.CHEST).isOf(EquipmentItemsME.GAURHOTH_PELT_JERKIN)
                && entity.getEquippedStack(EquipmentSlot.LEGS).isOf(EquipmentItemsME.GAURHOTH_PELT_LEGGINGS)
                && entity.getEquippedStack(EquipmentSlot.FEET).isOf(EquipmentItemsME.GAURHOTH_PELT_BOOTS);
    }

    // true when the hunter should pass the target by; a hunter it struck, or one this close, sees through it
    public static boolean isDisguised(LivingEntity target, Entity hunter) {
        if (!(target instanceof PlayerEntity) || !wearsFullSet(target)) return false;
        if (hunter instanceof LivingEntity living && living.getAttacker() == target) return false;
        if (target.squaredDistanceTo(hunter) < SNIFF_RANGE * SNIFF_RANGE) return false;
        return target.getEntityWorld().getBiome(target.getBlockPos()).matchesKey(BiomeKeyRegistryME.TAUR_NU_FUIN);
    }

    private static void tick(ServerWorld world) {
        if (world.getTime() % 20 != 0) return;
        for (ServerPlayerEntity player : world.getPlayers()) {
            EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
            if (speed == null) continue;
            boolean full = wearsFullSet(player);
            if (full && !speed.hasModifier(SPEED.id())) speed.addTemporaryModifier(SPEED);
            else if (!full && speed.hasModifier(SPEED.id())) speed.removeModifier(SPEED.id());
        }
    }
}

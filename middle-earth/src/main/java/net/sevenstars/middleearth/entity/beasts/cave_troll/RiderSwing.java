package net.sevenstars.middleearth.entity.beasts.cave_troll;

import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.Nullable;

public final class RiderSwing {
    private static final double PLAYER_BASE_ATTACK_SPEED = 4.0;
    private static final double PLAYER_BASE_ATTACK_DAMAGE = 1.0;
    private static final double FIST_DAMAGE = 1.0;
    private static final float DAMAGE_MULTIPLIER = 1.75f;

    private RiderSwing() {
    }

    @Nullable
    public static CaveTrollEntity steeredTroll(PlayerEntity player) {
        return player.getVehicle() instanceof CaveTrollEntity troll && troll.getControllingPassenger() == player ? troll : null;
    }

    public static boolean isSteeringTroll(PlayerEntity player) {
        return steeredTroll(player) != null;
    }

    // The held item's own attack: a spear's stab and its reach
    public static boolean ignoresHeldComponent(ComponentType<?> type) {
        return type == DataComponentTypes.PIERCING_WEAPON || type == DataComponentTypes.ATTACK_RANGE;
    }

    public static float cooldownTicks(CaveTrollEntity troll) {
        return (float)(20.0 / playerStat(troll, EntityAttributes.ATTACK_SPEED, PLAYER_BASE_ATTACK_SPEED));
    }

    public static void swing(ServerWorld world, CaveTrollEntity troll, PlayerEntity rider, Entity target) {
        if(!troll.isValidTarget(target)) {
            return;
        }

        float charge = rider.getAttackCooldownProgress(0.5f);
        rider.resetTicksSinceLastAttack();

        land(world, troll, target, damage(world, troll, target, charge), charge * charge);
    }

    static void land(ServerWorld world, CaveTrollEntity troll, Entity target, float damage, double knockback) {
        DamageSource source = troll.attackSource();
        troll.swingHand(Hand.MAIN_HAND);
        if(target.damage(world, source, damage)) {
            if(target instanceof LivingEntity living) {
                troll.knockAway(living, knockback);
            }
            EnchantmentHelper.onTargetDamaged(world, target, source, troll.getMainHandStack());
        }
        troll.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.5f, 0.6f);
    }

    // Vanilla's charge scaling
    private static float damage(ServerWorld world, CaveTrollEntity troll, Entity target, float charge) {
        float base = (float)weaponDamage(troll) * DAMAGE_MULTIPLIER;
        float enchantDamage = EnchantmentHelper.getDamage(world, troll.getMainHandStack(), target, troll.attackSource(), base) - base;
        return base * (0.2f + charge * charge * 0.8f) + enchantDamage * charge;
    }

    // The weapon's tooltip damage, or a fist when the troll holds nothing that hits
    private static double weaponDamage(CaveTrollEntity troll) {
        double bonus = playerStat(troll, EntityAttributes.ATTACK_DAMAGE, 0.0);
        return bonus > 0 ? PLAYER_BASE_ATTACK_DAMAGE + bonus : FIST_DAMAGE;
    }

    // The stat a player would have holding the troll's weapon
    static double playerStat(CaveTrollEntity troll, RegistryEntry<EntityAttribute> attribute, double base) {
        return troll.getMainHandStack().getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT)
                .applyOperations(attribute, base, EquipmentSlot.MAINHAND);
    }
}

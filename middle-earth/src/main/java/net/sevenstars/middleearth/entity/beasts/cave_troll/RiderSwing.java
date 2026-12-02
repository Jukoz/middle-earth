package net.sevenstars.middleearth.entity.beasts.cave_troll;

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
import net.minecraft.item.ItemStack;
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

    public static float cooldownTicks(CaveTrollEntity troll) {
        return (float)(20.0 / playerStat(troll, EntityAttributes.ATTACK_SPEED, PLAYER_BASE_ATTACK_SPEED));
    }

    public static void swing(ServerWorld world, CaveTrollEntity troll, PlayerEntity rider, Entity target) {
        if(!troll.isValidTarget(target)) {
            return;
        }

        float charge = rider.getAttackCooldownProgress(0.5f);
        rider.resetLastAttackedTicks();
        troll.swingHand(Hand.MAIN_HAND);

        DamageSource source = troll.getDamageSources().playerAttack(rider);
        ItemStack club = troll.getMainHandStack();
        if(target.damage(world, source, damage(world, troll, club, target, source, charge))) {
            if(target instanceof LivingEntity living) {
                troll.knockAway(living, charge * charge);
            }
            EnchantmentHelper.onTargetDamaged(world, target, source, club);
        }
        troll.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.5f, 0.6f);
    }

    // Vanilla's charge scaling
    private static float damage(ServerWorld world, CaveTrollEntity troll, ItemStack club, Entity target, DamageSource source, float charge) {
        float base = (float)weaponDamage(troll) * DAMAGE_MULTIPLIER;
        float enchantDamage = EnchantmentHelper.getDamage(world, club, target, source, base) - base;
        return base * (0.2f + charge * charge * 0.8f) + enchantDamage * charge;
    }

    // The weapon's tooltip damage, or a fist when the troll holds nothing that hits
    private static double weaponDamage(CaveTrollEntity troll) {
        double bonus = playerStat(troll, EntityAttributes.ATTACK_DAMAGE, 0.0);
        return bonus > 0 ? PLAYER_BASE_ATTACK_DAMAGE + bonus : FIST_DAMAGE;
    }

    // The stat a player would have holding the troll's weapon
    private static double playerStat(CaveTrollEntity troll, RegistryEntry<EntityAttribute> attribute, double base) {
        AttributeModifiersComponent component = troll.getMainHandStack().getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        double value = base;
        for(AttributeModifiersComponent.Entry entry : component.modifiers()) {
            if(!entry.attribute().equals(attribute) || !entry.slot().matches(EquipmentSlot.MAINHAND)) {
                continue;
            }
            double amount = entry.modifier().value();
            value += switch(entry.modifier().operation()) {
                case ADD_VALUE -> amount;
                case ADD_MULTIPLIED_BASE -> amount * base;
                case ADD_MULTIPLIED_TOTAL -> amount * value;
            };
        }
        return value;
    }
}

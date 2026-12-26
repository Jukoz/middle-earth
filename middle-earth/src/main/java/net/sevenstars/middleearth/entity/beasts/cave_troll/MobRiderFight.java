package net.sevenstars.middleearth.entity.beasts.cave_troll;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

// The mob rider walks the troll to its target and the troll strikes for it, with the blows a player rider has
class MobRiderFight {
    // Blocks between the two bodies
    private static final double SWING_REACH = 3.0;
    private static final double CHARGE_MIN_RANGE = 7.0;
    private static final double CHARGE_MAX_RANGE = 16.0;
    // Degrees a tick
    private static final float TURN_RATE = 30.0f;
    // In ticks. A player's swings follow the club's own speed
    private static final int SWING_COOLDOWN = 50;

    private final CaveTrollEntity troll;
    private int swingCooldown;

    MobRiderFight(CaveTrollEntity troll) {
        this.troll = troll;
    }

    void tick(ServerWorld world) {
        if(swingCooldown > 0) {
            swingCooldown--;
        }
        LivingEntity target = troll.getTarget();
        if(target == null) {
            return;
        }

        float yaw = yawTo(target);
        double gap = Math.sqrt(troll.getBoundingBox().squaredMagnitude(target.getBoundingBox()));
        if(troll.isSmashing() || troll.isCharging()) {
            finishBlow(yaw, gap);
        }
        else {
            startBlow(world, target, yaw, gap);
        }
    }

    private void finishBlow(float yaw, double gap) {
        if(gap <= SWING_REACH && !troll.smash.victims(yaw).isEmpty()) {
            troll.smash.skip();
        }
        if(!troll.isCharging()) {
            faceTowards(yaw);
        }
    }

    private void startBlow(ServerWorld world, LivingEntity target, float yaw, double gap) {
        boolean ready = troll.getChargeTimeout() == 0;
        boolean close = gap <= SWING_REACH;
        int victims = ready ? troll.smash.victims(yaw).size() : 0;
        // For a crowd, for one the swing can't reach and between swings
        if(victims > 1 || victims == 1 && (!close || swingCooldown > 0)) {
            faceTowards(yaw);
            troll.mobRiderSmash();
        }
        else if(close) {
            if(swingCooldown == 0 && MathHelper.angleBetween(troll.getBodyYaw(), yaw) <= TURN_RATE) {
                swing(world, target);
            }
            else {
                faceTowards(yaw);
            }
        }
        else if(ready && gap >= CHARGE_MIN_RANGE && gap <= CHARGE_MAX_RANGE && troll.canSee(target)) {
            faceTowards(yaw);
            troll.setCharging(true);
            troll.setChargeTimeout(troll.maxChargeCooldown());
            troll.startSmash();
        }
    }

    private void swing(ServerWorld world, LivingEntity target) {
        swingCooldown = SWING_COOLDOWN;
        float damage = (float)troll.getAttributeValue(EntityAttributes.ATTACK_DAMAGE) + troll.riderDamageBonus();
        RiderSwing.land(world, troll, target, damage, 1.0);
    }

    // The way it faces when the target is right on top of it, where the angle is nothing but noise
    private float yawTo(LivingEntity target) {
        Vec3d way = target.getEntityPos().subtract(troll.getEntityPos());
        return way.horizontalLengthSquared() < 0.25 ? troll.getBodyYaw() : way.getYawAndPitch().y;
    }

    private void faceTowards(float yaw) {
        float turned = MathHelper.stepUnwrappedAngleTowards(troll.getBodyYaw(), yaw, TURN_RATE);
        troll.setYaw(turned);
        troll.setBodyYaw(turned);
        troll.setHeadYaw(turned);
    }
}

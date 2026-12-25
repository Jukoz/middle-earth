package net.sevenstars.middleearth.entity.beasts.cave_troll;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.sound.SoundsME;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// The smash from wind-up to landing, whoever began it. Server side only
class CaveTrollSlam {
    // Ticks. A charge lasts as long, so the slam lands as it ends
    static final int WINDUP = 30;
    // Ticks into the smash animation where the downswing starts
    static final int DOWNSWING_TICK = 27;
    private static final double REACH = 2.5;
    private static final double RADIUS = 5.0;
    private static final double HEIGHT = 1.5;

    private final CaveTrollEntity troll;
    // 100 is a player's full jump, a troll's own can go over
    private float strength;
    private int startedAt;
    // Null when a player or the troll itself began it
    private @Nullable MobEntity rider;

    CaveTrollSlam(CaveTrollEntity troll) {
        this.troll = troll;
    }

    // A player's strength comes from how long the jump was held
    void windUp() {
        windUp(troll.getRandom().nextBetween(75, 125));
    }

    void windUp(float strength) {
        troll.setSmashing(true);
        this.strength = strength;
        this.startedAt = troll.age;
        this.rider = troll.getMobRider();
    }

    void tick(ServerWorld world) {
        if(!troll.isSmashing()) {
            return;
        }
        // With its rider gone, the slam and the charge would hit that one's friends
        if(rider != null && troll.getMobRider() != rider) {
            troll.setSmashing(false);
            troll.setCharging(false);
        }
        else if(troll.isAlive() && troll.age - startedAt > WINDUP) {
            smashAttack(world);
        }
    }

    // Cuts a charge short with the slam
    void skip() {
        if(troll.isCharging() && troll.isSmashing() && troll.age - startedAt < DOWNSWING_TICK) {
            troll.setCharging(false);
            startedAt = troll.age - DOWNSWING_TICK;
            troll.getEntityWorld().sendEntityStatus(troll, CaveTrollEntity.SKIP_TO_SLAM_STATUS);
        }
    }

    // What a smash that way would hit
    List<Entity> victims(float yaw) {
        return victims(impactPoint(yaw));
    }

    // Everything within the radius and up to HEIGHT off the ground is hit
    private List<Entity> victims(Vec3d impact) {
        Box box = new Box(impact.subtract(RADIUS, 0, RADIUS), impact.add(RADIUS, HEIGHT, RADIUS));
        return troll.getEntityWorld().getOtherEntities(troll, box, entity -> entity.isAlive() && troll.isValidTarget(entity) && isWithinRadius(entity.getBoundingBox(), impact));
    }

    private static boolean isWithinRadius(Box box, Vec3d impact) {
        return box.squaredMagnitude(impact.withAxis(Direction.Axis.Y, box.minY)) <= RADIUS * RADIUS;
    }

    // The fists land in front of the troll
    private Vec3d impactPoint(float yaw) {
        return troll.getEntityPos().add(Vec3d.fromPolar(0.0f, yaw).multiply(REACH));
    }

    private void smashAttack(ServerWorld world) {
        troll.setSmashing(false);
        Vec3d impact = impactPoint(troll.getBodyYaw());
        float charge = strength / 100f;
        double fullDamage = troll.getAttributeBaseValue(EntityAttributes.ATTACK_DAMAGE) + RiderSwing.playerStat(troll, EntityAttributes.ATTACK_DAMAGE, 0.0);
        float damage = (float)(fullDamage * (0.4f + 0.6f * charge)) + troll.riderDamageBonus();

        for(Entity entity : victims(impact)) {
            if(entity.damage(world, troll.attackSource(), damage) && entity instanceof LivingEntity living) {
                troll.knockAway(living, impact, 0.6 + 0.8 * charge);
            }
        }

        spawnParticles(world, BlockPos.ofFloored(impact));
        troll.playSound(SoundsME.TROLL_SLAM, 1.5f, 1.0f);
    }

    private static void spawnParticles(ServerWorld world, BlockPos impact) {
        int radius = MathHelper.floor(RADIUS);
        for(int x = -radius; x <= radius; x++) {
            for(int z = -radius; z <= radius; z++) {
                if(x * x + z * z > RADIUS * RADIUS) {
                    continue;
                }
                BlockPos ground = impact.add(x, -1, z);
                BlockStateParticleEffect particles = new BlockStateParticleEffect(ParticleTypes.BLOCK, world.getBlockState(ground));
                world.spawnParticles(particles, ground.getX() + 0.5, impact.getY(), ground.getZ() + 0.5, 7, 0.5, 0.3, 0.5, 0.2);
            }
        }
    }
}

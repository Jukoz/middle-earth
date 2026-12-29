package net.sevenstars.middleearth.entity.beasts.trolls;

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
public final class TrollSmash {
    // Ticks into the smash animation where the downswing starts
    static final int DOWNSWING_TICK = 27;
    private static final double REACH = 2.5;
    private static final double RADIUS = 5.0;
    private static final double HEIGHT = 1.5;

    private final AbstractTrollEntity troll;
    // 100 is a player's full jump, a troll's own can go over
    private float strength;
    private int startedAt;
    // Null when a player or the troll itself began it
    private @Nullable MobEntity rider;

    TrollSmash(AbstractTrollEntity troll) {
        this.troll = troll;
    }

    public void windUp(float strength) {
        troll.setSmashing(true);
        this.strength = strength;
        this.startedAt = troll.age;
        this.rider = troll.getMobRider();
    }

    void tick(ServerWorld world) {
        if(!troll.isSmashing()) {
            return;
        }
        // With its rider gone, the smash and the charge would hit that one's friends
        if(rider != null && troll.getMobRider() != rider) {
            troll.setSmashing(false);
            troll.setCharging(false);
        }
        else if(troll.isAlive() && troll.age - startedAt > AbstractTrollEntity.WIND_UP_TICKS) {
            smashAttack(world);
        }
    }

    // Cuts a charge short with the smash
    public void skip() {
        if(troll.isCharging() && troll.isSmashing() && troll.age - startedAt < DOWNSWING_TICK) {
            troll.setCharging(false);
            startedAt = troll.age - DOWNSWING_TICK;
            troll.getEntityWorld().sendEntityStatus(troll, AbstractTrollEntity.SKIP_TO_DOWNSWING_STATUS);
        }
    }

    // What a smash that way would hit
    public List<LivingEntity> victims(float yaw) {
        return victims(impactPoint(yaw));
    }

    // Everything within the radius and up to HEIGHT off the ground is hit
    private List<LivingEntity> victims(Vec3d impact) {
        Box box = new Box(impact.subtract(RADIUS, 0, RADIUS), impact.add(RADIUS, HEIGHT, RADIUS));
        return troll.getEntityWorld().getEntitiesByClass(LivingEntity.class, box, entity -> entity != troll && entity.isAlive() && troll.isValidTarget(entity) && isWithinRadius(entity.getBoundingBox(), impact));
    }

    private static boolean isWithinRadius(Box box, Vec3d impact) {
        return box.squaredMagnitude(impact.withAxis(Direction.Axis.Y, box.minY)) <= RADIUS * RADIUS;
    }

    // The fists land in front of the troll
    private Vec3d impactPoint(float yaw) {
        return troll.getEntityPos().add(Vec3d.fromPolar(0.0f, yaw).multiply(REACH));
    }

    private void smashAttack(ServerWorld world) {
        Vec3d impact = impactPoint(troll.getBodyYaw());
        float charge = strength / 100f;
        double fullDamage = troll.getAttributeBaseValue(EntityAttributes.ATTACK_DAMAGE) + troll.weaponStat(EntityAttributes.ATTACK_DAMAGE, 0.0);
        float damage = (float)(fullDamage * (0.4f + 0.6f * charge)) + troll.riderDamageBonus();

        for(LivingEntity victim : victims(impact)) {
            if(victim.damage(world, troll.attackSource(), damage)) {
                troll.knockAway(victim, impact, 0.6 + 0.8 * charge);
            }
        }

        // After the hits, a blocked one asks getWeaponDisableBlockingForSeconds
        troll.setSmashing(false);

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

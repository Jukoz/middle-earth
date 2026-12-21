package net.sevenstars.middleearth.features.deepcreatures;

import net.minecraft.block.BlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * The frear (entity id nameless_thing_1). Calm in the dark: it stops to watch players and breathes. A light
 * coming up nearby, a player lingering close or a blow turns it. Eyes open in the dark for an aimed bite; in light
 * they shut and it sweeps its claws and smashes the lights around it. Its hiss lays Dread on everyone near. It heals
 * when left alone and burrows away when badly hurt.
 */
public class FrearEntity extends HostileEntity {
    public static final byte BITE = 90, CLAW = 91;
    private static final TrackedData<Boolean> EYES_SHUT = DataTracker.registerData(FrearEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> HISSING = DataTracker.registerData(FrearEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> BURROW = DataTracker.registerData(FrearEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private static final float BITE_DAMAGE = 9, SWEEP_DAMAGE = 7, SWEEP_REACH = 2.5F;
    private static final int WATCH_RANGE = 24, CLOSE = 5, CLOSE_TICKS = 60, LIGHT_RANGE = 8, CALM_AFTER = 600;
    private static final int HISS_RANGE = 10, HISS_TICKS = 80, HISS_COOLDOWN = 300, DREAD_TICKS = 400;
    private static final int REGEN_AFTER = 200, BURROW_TICKS = 40, BREAK_RANGE = 3;

    public final AnimationState idleState = new AnimationState();
    public final AnimationState biteState = new AnimationState();
    public final AnimationState clawState = new AnimationState();

    private boolean angry;
    private int closeTicks, calmTicks, hissTicks, hissCooldown = 100, lastLight = -1, breakCooldown;

    public FrearEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 20;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
            .add(EntityAttributes.MAX_HEALTH, 80.0)
            .add(EntityAttributes.ARMOR, 6.0)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.15)
            .add(EntityAttributes.ATTACK_DAMAGE, BITE_DAMAGE)
            .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.8)
            .add(EntityAttributes.FOLLOW_RANGE, 32.0)
            .add(EntityAttributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new HoldStillGoal(this));
        goalSelector.add(2, new SlowMeleeGoal(this, 1.2, 40));
        goalSelector.add(3, new WatchGoal(this));
        goalSelector.add(5, new WanderAroundGoal(this, 0.7, 160));
        goalSelector.add(6, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(EYES_SHUT, false);
        builder.add(HISSING, false);
        builder.add(BURROW, 0);
    }

    public boolean eyesShut() {
        return dataTracker.get(EYES_SHUT);
    }

    public boolean hissing() {
        return dataTracker.get(HISSING);
    }

    public int burrowTicks() {
        return dataTracker.get(BURROW);
    }

    public boolean isAngry() {
        return angry;
    }

    private void anger(@Nullable LivingEntity at) {
        angry = true;
        calmTicks = 0;
        if (at != null && !(at instanceof PlayerEntity p && (p.isCreative() || p.isSpectator()))) setTarget(at);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (target != null) {
            angry = true;
            calmTicks = 0;
        }
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (burrowTicks() > 0) {
            tickBurrow(world);
            return;
        }
        dataTracker.set(EYES_SHUT, Deep.inLight(this, 4));
        if (age % 10 == 0) senseTriggers(world);
        if (angry && getTarget() == null && ++calmTicks > CALM_AFTER) {
            angry = false;
            calmTicks = 0;
        }
        tickHiss(world);
        if (eyesShut() && angry && --breakCooldown <= 0) {
            breakCooldown = 40;
            breakLights(world, 2);
        }
        if (hurtTime == 0 && age - getLastAttackedTime() > REGEN_AFTER && age % 20 == 0 && getHealth() < getMaxHealth()) heal(1);
    }

    // a player lingering close, or the light around it rising (someone set down a torch or walked up with one)
    private void senseTriggers(ServerWorld world) {
        PlayerEntity nearest = world.getClosestPlayer(this, WATCH_RANGE);
        boolean valid = nearest != null && !nearest.isCreative() && !nearest.isSpectator();
        if (!angry && valid && squaredDistanceTo(nearest) < CLOSE * CLOSE) {
            closeTicks += 10;
            if (closeTicks >= CLOSE_TICKS) anger(nearest);
        } else {
            closeTicks = 0;
        }
        int light = 0;
        BlockPos pos = getBlockPos();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            light = Math.max(light, Deep.blockLight(world, pos.add((int) Math.round(Math.cos(a) * LIGHT_RANGE * 0.6), 1, (int) Math.round(Math.sin(a) * LIGHT_RANGE * 0.6))));
        }
        light = Math.max(light, Deep.blockLight(world, pos.up()));
        if (lastLight >= 0 && light >= lastLight + 4 && valid && squaredDistanceTo(nearest) < 16 * 16) anger(nearest);
        lastLight = light;
    }

    private void tickHiss(ServerWorld world) {
        if (hissCooldown > 0) hissCooldown--;
        LivingEntity target = getTarget();
        if (hissTicks == 0 && hissCooldown == 0 && angry && target != null && squaredDistanceTo(target) < HISS_RANGE * HISS_RANGE && canSee(target)) {
            hissTicks = 1;
            dataTracker.set(HISSING, true);
            playSound(SoundEvents.ENTITY_CAT_HISS, 3.0F, 0.35F);
        }
        if (hissTicks == 0) return;
        getNavigation().stop();
        if (target != null) getLookControl().lookAt(target, 30, 30);
        if (hissTicks % 20 == 0) {
            int level = Math.min(2, hissTicks / 20 - 1);
            for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(HISS_RANGE), p -> !p.isCreative() && !p.isSpectator())) {
                player.addStatusEffect(new StatusEffectInstance(DeepCreatures.DREAD, DREAD_TICKS, level), this);
            }
            playSound(SoundEvents.ENTITY_CAT_HISS, 2.0F, 0.3F);
        }
        if (++hissTicks > HISS_TICKS || target == null) {
            hissTicks = 0;
            hissCooldown = HISS_COOLDOWN;
            dataTracker.set(HISSING, false);
        }
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        if (eyesShut()) {
            world.sendEntityStatus(this, CLAW);
            Vec3d facing = getRotationVec(1.0F).multiply(1, 0, 1).normalize();
            Vec3d center = getEntityPos().add(facing.multiply(getWidth() * 0.5 + 1));
            boolean hit = false;
            for (LivingEntity victim : world.getEntitiesByClass(LivingEntity.class, new Box(center, center).expand(SWEEP_REACH, 1.5, SWEEP_REACH).stretch(0, 1.5, 0),
                    e -> e != this && !(e instanceof FrearEntity) && e.isAlive())) {
                hit |= Deep.hit(world, this, victim, DeepCreatures.FREAR_DAMAGE, SWEEP_DAMAGE);
            }
            breakLights(world, 3);
            return hit;
        }
        world.sendEntityStatus(this, BITE);
        return Deep.hit(world, this, target, DeepCreatures.FREAR_DAMAGE, (float) getAttributeValue(EntityAttributes.ATTACK_DAMAGE));
    }

    private void breakLights(ServerWorld world, int max) {
        BlockPos center = getBlockPos();
        int broken = 0;
        for (BlockPos pos : BlockPos.iterateOutwards(center.up(), BREAK_RANGE, BREAK_RANGE, BREAK_RANGE)) {
            BlockState state = world.getBlockState(pos);
            if (!Deep.isBreakableLight(state)) continue;
            world.breakBlock(pos, !Deep.snuffedOut(state), this, 512);
            if (++broken >= max) return;
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (burrowTicks() > 0) return false;
        boolean hurt = super.damage(world, source, amount);
        if (hurt && source.getAttacker() instanceof LivingEntity attacker) anger(attacker);
        if (hurt && isAlive() && getHealth() < getMaxHealth() * 0.25F) {
            dataTracker.set(BURROW, 1);
            dataTracker.set(HISSING, false);
            hissTicks = 0;
            getNavigation().stop();
            setTarget(null);
        }
        return hurt;
    }

    private void tickBurrow(ServerWorld world) {
        int t = burrowTicks();
        getNavigation().stop();
        setVelocity(Vec3d.ZERO);
        BlockState floor = world.getBlockState(getBlockPos().down());
        if (!floor.isAir()) {
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, floor), getX(), getY() + 0.2, getZ(), 12, getWidth() * 0.4, 0.2, getWidth() * 0.4, 0.15);
        }
        if (t % 8 == 0) playSound(floor.getSoundGroup().getBreakSound(), 1.5F, 0.6F);
        if (t >= BURROW_TICKS) {
            discard();
            return;
        }
        dataTracker.set(BURROW, t + 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (getEntityWorld().isClient()) idleState.startIfNotRunning(age);
    }

    @Override
    public void handleStatus(byte status) {
        if (status == BITE) biteState.start(age);
        else if (status == CLAW) clawState.start(age);
        else super.handleStatus(status);
    }

    @Override
    public boolean isPushable() {
        return burrowTicks() == 0;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return !angry && super.canImmediatelyDespawn(distanceSquared);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putBoolean("Angry", angry);
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        angry = view.getBoolean("Angry", false);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return angry ? SoundEvents.ENTITY_WARDEN_ANGRY : SoundEvents.ENTITY_WARDEN_SNIFF;
    }

    @Override
    public int getMinAmbientSoundDelay() {
        return 100;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_WARDEN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ENTITY_WARDEN_STEP, 0.8F, 0.7F);
    }

    @Override
    public float getSoundPitch() {
        return 0.6F + random.nextFloat() * 0.1F;
    }

    private static class HoldStillGoal extends Goal {
        private final FrearEntity frear;

        HoldStillGoal(FrearEntity frear) {
            this.frear = frear;
            setControls(EnumSet.of(Control.MOVE, Control.JUMP));
        }

        @Override
        public boolean canStart() {
            return frear.hissing() || frear.burrowTicks() > 0;
        }

        @Override
        public void start() {
            frear.getNavigation().stop();
        }
    }

    // stops and watches the nearest player while calm
    private static class WatchGoal extends Goal {
        private final FrearEntity frear;
        private PlayerEntity watched;

        WatchGoal(FrearEntity frear) {
            this.frear = frear;
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            if (frear.isAngry()) return false;
            watched = frear.getEntityWorld().getClosestPlayer(frear, WATCH_RANGE);
            return watched != null && !watched.isSpectator() && frear.canSee(watched);
        }

        @Override
        public boolean shouldContinue() {
            return !frear.isAngry() && watched.isAlive() && frear.squaredDistanceTo(watched) < WATCH_RANGE * WATCH_RANGE;
        }

        @Override
        public void start() {
            frear.getNavigation().stop();
        }

        @Override
        public void tick() {
            frear.getLookControl().lookAt(watched, 10, frear.getMaxLookPitchChange());
        }
    }

    static class SlowMeleeGoal extends MeleeAttackGoal {
        private final int interval;

        SlowMeleeGoal(PathAwareEntity mob, double speed, int interval) {
            super(mob, speed, true);
            this.interval = interval;
        }

        @Override
        protected int getMaxCooldown() {
            return getTickCount(interval);
        }
    }

    static List<PlayerEntity> playersNear(World world, Entity around, double range) {
        return world.getEntitiesByClass(PlayerEntity.class, around.getBoundingBox().expand(range), p -> !p.isSpectator() && !p.isCreative());
    }

    static float yawTo(Entity from, Vec3d to) {
        return (float) (MathHelper.atan2(to.z - from.getZ(), to.x - from.getX()) * MathHelper.DEGREES_PER_RADIAN) - 90.0F;
    }
}

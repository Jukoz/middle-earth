package net.sevenstars.middleearth.features.deepcreatures;

import net.minecraft.entity.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * The Lung Kraken (nameless_thing_5): one to a deep-dark lake, kept once spawned. It lies near the bottom and drifts;
 * a player in its lake, or at its shore, brings it surging up out of the water for a bite that pulls them in. Then it
 * sinks back home and waits before the next lunge.
 */
public class LungKrakenEntity extends HostileEntity {
    public static final int RESTING = 0, LUNGING = 1, SINKING = 2;
    private static final TrackedData<Integer> MODE = DataTracker.registerData(LungKrakenEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final int SENSE = 20, SHORE = 3, ROAM = 10, LUNGE_TICKS = 40, SINK_TICKS = 60, COOLDOWN = 160;
    private static final float BITE = 14;

    @Nullable private BlockPos home;
    @Nullable private PlayerEntity prey;
    private int modeTicks, cooldown;
    private Vec3d drift = Vec3d.ZERO;

    public LungKrakenEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 40;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
            .add(EntityAttributes.MAX_HEALTH, 120.0)
            .add(EntityAttributes.ARMOR, 8.0)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.2)
            .add(EntityAttributes.ATTACK_DAMAGE, BITE)
            .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(EntityAttributes.FOLLOW_RANGE, SENSE);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MODE, RESTING);
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, @Nullable EntityData data) {
        setPersistent();
        home = getBlockPos();
        return super.initialize(world, difficulty, reason, data);
    }

    public int mode() {
        return dataTracker.get(MODE);
    }

    private void setMode(int mode) {
        dataTracker.set(MODE, mode);
        modeTicks = 0;
    }

    @Override
    public boolean canBreatheInWater() {
        return true;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (home == null) home = getBlockPos();
        modeTicks++;
        if (cooldown > 0) cooldown--;
        setNoGravity(isTouchingWater());
        switch (mode()) {
            case LUNGING -> lunge(world);
            case SINKING -> {
                steer(Vec3d.ofCenter(home), 0.06, 0.3);
                if (modeTicks > SINK_TICKS) setMode(RESTING);
            }
            default -> rest(world);
        }
    }

    private void rest(ServerWorld world) {
        if (age % 60 == 0 || drift == Vec3d.ZERO) {
            drift = Vec3d.ofCenter(home).add(random.nextGaussian() * ROAM * 0.5, random.nextGaussian(), random.nextGaussian() * ROAM * 0.5);
        }
        if (isTouchingWater()) steer(drift, 0.01, 0.08);
        else steer(Vec3d.ofCenter(home), 0.05, 0.3);
        if (age % 40 == 0 && getHealth() < getMaxHealth() && world.getClosestPlayer(this, SENSE * 1.5) == null) heal(2);
        if (cooldown > 0 || age % 5 != 0) return;
        for (PlayerEntity player : FrearEntity.playersNear(world, this, SENSE)) {
            if (player.isTouchingWater() && lakeAround(world, player.getBlockPos(), 1) || lakeAround(world, player.getBlockPos(), SHORE)) {
                prey = player;
                setMode(LUNGING);
                playSound(SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 2.5F, 0.4F);
                return;
            }
        }
    }

    private void lunge(ServerWorld world) {
        if (prey == null || !prey.isAlive() || modeTicks > LUNGE_TICKS) {
            sink();
            return;
        }
        steer(prey.getEyePos(), 0.12, 0.7);
        getLookControl().lookAt(prey);
        setYaw(FrearEntity.yawTo(this, prey.getEntityPos()));
        bodyYaw = getYaw();
        if (getBoundingBox().expand(1.5).intersects(prey.getBoundingBox())) {
            if (Deep.hit(world, this, prey, DeepCreatures.KRAKEN_DAMAGE, (float) getAttributeValue(EntityAttributes.ATTACK_DAMAGE))) {
                Vec3d pull = Vec3d.ofCenter(home).subtract(prey.getEntityPos()).normalize().multiply(0.9);
                prey.addVelocity(pull.x, Math.min(pull.y, -0.2), pull.z);
                prey.velocityDirty = true;
            }
            playSound(SoundEvents.ENTITY_EVOKER_FANGS_ATTACK, 2.0F, 0.5F);
            sink();
        }
    }

    private void sink() {
        prey = null;
        cooldown = COOLDOWN;
        setMode(SINKING);
    }

    private void steer(Vec3d to, double accel, double max) {
        Vec3d dir = to.subtract(getEntityPos());
        if (dir.lengthSquared() < 0.25) return;
        Vec3d v = getVelocity().multiply(0.9).add(dir.normalize().multiply(accel));
        if (v.length() > max) v = v.normalize().multiply(max);
        setVelocity(v);
        if (mode() != LUNGING && v.horizontalLengthSquared() > 1.0E-4) {
            setYaw(FrearEntity.yawTo(this, getEntityPos().add(v)));
            bodyYaw = getYaw();
        }
    }

    // water of the kraken's own lake near a spot: within reach of home
    private boolean lakeAround(World world, BlockPos at, int reach) {
        if (home == null || !at.isWithinDistance(home, SENSE + ROAM)) return false;
        for (BlockPos pos : BlockPos.iterate(at.add(-reach, -1, -reach), at.add(reach, 0, reach))) {
            FluidState fluid = world.getFluidState(pos);
            if (fluid.isIn(FluidTags.WATER) && fluid.isStill()) return true;
        }
        return false;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        boolean hurt = super.damage(world, source, amount);
        if (hurt && mode() == RESTING && cooldown == 0 && source.getAttacker() instanceof PlayerEntity player) {
            prey = player;
            setMode(LUNGING);
        }
        return hurt;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluids() {
        return false;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean handleFallDamage(double fallDistance, float damagePerDistance, DamageSource source) {
        return false;
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        if (home != null) view.putLong("Home", home.asLong());
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        long h = view.getLong("Home", Long.MIN_VALUE);
        home = h == Long.MIN_VALUE ? null : BlockPos.fromLong(h);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isTouchingWater() ? SoundEvents.ENTITY_ELDER_GUARDIAN_AMBIENT : SoundEvents.ENTITY_ELDER_GUARDIAN_AMBIENT_LAND;
    }

    @Override
    public int getMinAmbientSoundDelay() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_ELDER_GUARDIAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_ELDER_GUARDIAN_DEATH;
    }

    @Override
    public float getSoundPitch() {
        return 0.45F;
    }
}

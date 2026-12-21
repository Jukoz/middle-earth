package net.sevenstars.middleearth.features.deepcreatures;

import net.minecraft.block.BlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.SpiderNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * The Silent One (nameless_thing_4): hangs from cave ceilings like a stalactite, coloured like the stone around it.
 * It drops onto a player passing underneath or glides down at one further off, bites, then flies back up to a ceiling
 * and hides again. It hunts frear babies the same way. On the ground it climbs like a spider.
 */
public class SilentOneEntity extends HostileEntity {
    public static final int STONE = 0, MEDGON = 1, BASALT = 2, DEEPSLATE = 3;
    public static final int WALKING = 0, HANGING = 1, SWOOPING = 2, RETURNING = 3;
    public static final byte BITE = 90;
    private static final TrackedData<Integer> CAMO = DataTracker.registerData(SilentOneEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> MODE = DataTracker.registerData(SilentOneEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> CLIMBING = DataTracker.registerData(SilentOneEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private static final int DROP_WIDTH = 3, DROP_DEPTH = 12, SWOOP_RANGE = 16, SWOOP_TICKS = 50, RETURN_TICKS = 160;
    private static final float DROP_DAMAGE = 8;

    public final AnimationState biteState = new AnimationState();

    @Nullable private LivingEntity prey;
    private int modeTicks;
    private boolean dropping;

    public SilentOneEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 10;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
            .add(EntityAttributes.MAX_HEALTH, 30.0)
            .add(EntityAttributes.ARMOR, 4.0)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.28)
            .add(EntityAttributes.ATTACK_DAMAGE, 6.0)
            .add(EntityAttributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new HeldGoal(this));
        goalSelector.add(2, new FrearEntity.SlowMeleeGoal(this, 1.2, 20));
        goalSelector.add(5, new WanderAroundGoal(this, 0.8));
        goalSelector.add(6, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, FrearBabyEntity.class, true));
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new SpiderNavigation(this, world);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(CAMO, STONE);
        builder.add(MODE, WALKING);
        builder.add(CLIMBING, false);
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, @Nullable EntityData data) {
        dataTracker.set(CAMO, camoFor(world.getBlockState(BlockPos.ofFloored(getX(), getBoundingBox().maxY + 0.5, getZ()))));
        return super.initialize(world, difficulty, reason, data);
    }

    // the stone it hangs from, or failing that the floor's
    private static int camoFor(BlockState state) {
        String path = Registries.BLOCK.getId(state.getBlock()).getPath();
        if (path.contains("medgon")) return MEDGON;
        if (path.contains("basalt") || path.contains("blackstone") || path.contains("tuff")) return BASALT;
        if (path.contains("deepslate")) return DEEPSLATE;
        return STONE;
    }

    public int camo() {
        return dataTracker.get(CAMO);
    }

    public int mode() {
        return dataTracker.get(MODE);
    }

    public void hang() {
        setMode(HANGING);
        setVelocity(Vec3d.ZERO);
        getNavigation().stop();
        setTarget(null);
        prey = null;
    }

    private void setMode(int mode) {
        dataTracker.set(MODE, mode);
        modeTicks = 0;
        setNoGravity(mode != WALKING);
    }

    @Override
    public boolean isClimbing() {
        return dataTracker.get(CLIMBING);
    }

    @Override
    public void tick() {
        super.tick();
        if (!getEntityWorld().isClient()) dataTracker.set(CLIMBING, horizontalCollision && mode() == WALKING);
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        modeTicks++;
        switch (mode()) {
            case HANGING -> tickHanging(world);
            case SWOOPING -> tickSwoop(world);
            case RETURNING -> tickReturn(world);
            default -> {
                if (dropping) landOn(world);
                // back up after a fight, or when left with nothing to do
                if (getTarget() == null && modeTicks > 100 && age % 20 == 0 && ceilingAbove(world) != null) setMode(RETURNING);
            }
        }
    }

    private void tickHanging(ServerWorld world) {
        setVelocity(Vec3d.ZERO);
        if (!touchingCeiling(world)) {
            setMode(WALKING);
            return;
        }
        if (age % 5 != 0) return;
        Box below = new Box(getX() - DROP_WIDTH, getY() - DROP_DEPTH, getZ() - DROP_WIDTH, getX() + DROP_WIDTH, getY(), getZ() + DROP_WIDTH);
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, below, p -> !p.isSpectator() && !p.isCreative() && canSee(p))) {
            prey = player;
            dropping = true;
            setMode(WALKING);
            return;
        }
        LivingEntity target = null;
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(SWOOP_RANGE),
                e -> (e instanceof PlayerEntity p && !p.isSpectator() && !p.isCreative() || e instanceof FrearBabyEntity) && canSee(e))) {
            if (target == null || squaredDistanceTo(e) < squaredDistanceTo(target)) target = e;
        }
        if (target != null) {
            prey = target;
            setMode(SWOOPING);
            playSound(SoundEvents.ENTITY_PHANTOM_SWOOP, 0.6F, 0.5F);
        }
    }

    private void tickSwoop(ServerWorld world) {
        if (prey == null || !prey.isAlive() || modeTicks > SWOOP_TICKS) {
            setMode(prey != null && prey.isAlive() ? WALKING : RETURNING);
            if (prey != null && prey.isAlive()) setTarget(prey);
            return;
        }
        Vec3d to = prey.getEyePos().subtract(0, 0.5, 0).subtract(getEntityPos());
        setVelocity(getVelocity().multiply(0.8).add(to.normalize().multiply(0.12)));
        getLookControl().lookAt(prey);
        if (getBoundingBox().expand(0.6).intersects(prey.getBoundingBox())) {
            world.sendEntityStatus(this, BITE);
            Deep.hit(world, this, prey, DeepCreatures.SILENT_ONE_DAMAGE, (float) getAttributeValue(EntityAttributes.ATTACK_DAMAGE));
            setMode(RETURNING);
        }
    }

    private void tickReturn(ServerWorld world) {
        if (touchingCeiling(world)) {
            hang();
            return;
        }
        BlockPos ceiling = ceilingAbove(world);
        if (ceiling == null || modeTicks > RETURN_TICKS) {
            setMode(WALKING);
            return;
        }
        Vec3d to = Vec3d.ofBottomCenter(ceiling).subtract(0, getHeight(), 0).subtract(getEntityPos());
        setVelocity(getVelocity().multiply(0.8).add(to.normalize().multiply(0.08)));
    }

    private void landOn(ServerWorld world) {
        if (prey != null && getBoundingBox().expand(0.3).intersects(prey.getBoundingBox())) {
            Deep.hit(world, this, prey, DeepCreatures.SILENT_ONE_DAMAGE, DROP_DAMAGE);
            setTarget(prey);
            dropping = false;
        }
        if (isOnGround()) {
            dropping = false;
            if (prey != null && prey.isAlive()) setTarget(prey);
        }
    }

    private boolean touchingCeiling(World world) {
        BlockPos up = BlockPos.ofFloored(getX(), getBoundingBox().maxY + 0.1, getZ());
        return world.getBlockState(up).isSolidBlock(world, up);
    }

    @Nullable
    private BlockPos ceilingAbove(World world) {
        BlockPos.Mutable pos = BlockPos.ofFloored(getX(), getBoundingBox().maxY, getZ()).mutableCopy();
        for (int i = 0; i < 16; i++, pos.move(0, 1, 0)) {
            if (world.getBlockState(pos).isSolidBlock(world, pos)) return pos.toImmutable();
            if (!world.isAir(pos)) return null;
        }
        return null;
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        world.sendEntityStatus(this, BITE);
        return Deep.hit(world, this, target, DeepCreatures.SILENT_ONE_DAMAGE, (float) getAttributeValue(EntityAttributes.ATTACK_DAMAGE));
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        boolean hurt = super.damage(world, source, amount);
        if (hurt && mode() != WALKING) setMode(WALKING);
        return hurt;
    }

    @Override
    public void handleStatus(byte status) {
        if (status == BITE) biteState.start(age);
        else super.handleStatus(status);
    }

    @Override
    public boolean handleFallDamage(double fallDistance, float damagePerDistance, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return mode() == WALKING;
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putInt("Camo", camo());
        view.putBoolean("Hanging", mode() == HANGING);
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        dataTracker.set(CAMO, view.getInt("Camo", STONE));
        if (view.getBoolean("Hanging", false)) setMode(HANGING);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PHANTOM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    public float getSoundPitch() {
        return 0.5F + random.nextFloat() * 0.1F;
    }

    private static class HeldGoal extends Goal {
        private final SilentOneEntity silent;

        HeldGoal(SilentOneEntity silent) {
            this.silent = silent;
            setControls(EnumSet.of(Control.MOVE, Control.JUMP, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            return silent.mode() != WALKING;
        }

        @Override
        public void start() {
            silent.getNavigation().stop();
        }
    }
}

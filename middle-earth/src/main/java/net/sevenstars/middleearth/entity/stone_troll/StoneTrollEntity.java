package net.sevenstars.middleearth.entity.stone_troll;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.conversion.EntityConversionContext;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.profiler.Profiler;
import net.minecraft.util.profiler.Profilers;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.biome.Biome;
import net.sevenstars.api.entity.SittingEntity;
import net.sevenstars.api.entity.SleepingEntity;
import net.sevenstars.api.registries.brain.SchedulesAPI;
import net.sevenstars.api.utils.EntityAnimationUtil;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.utils.SpawnUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;

public class StoneTrollEntity extends PathAwareEntity implements SleepingEntity, SittingEntity, InventoryOwner {
    public static final TrackedData<Integer> PETRIFYING = DataTracker.registerData(StoneTrollEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> SLEEPING = DataTracker.registerData(StoneTrollEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> SITTING = DataTracker.registerData(StoneTrollEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private final int PETRIFYING_DURATION = 600;
    public final AnimationState sleepingAnimationState = new AnimationState();
    public final AnimationState lieDownAnimationState = new AnimationState();
    public final AnimationState wakeUpAnimationState = new AnimationState();
    public final AnimationState sitDownAnimationState = new AnimationState();
    public final AnimationState standUpAnimationState = new AnimationState();
    private int startSleepingAnimationSequenceStateIdx = 0;
    private final SimpleInventory inventory = new SimpleInventory(8);

    private final List<Pair<AnimationState, Integer>> startSleepingSequence = List.of(
            Pair.of(sitDownAnimationState, 2050),
            Pair.of(lieDownAnimationState, 2000),
            Pair.of(sleepingAnimationState, -1)
    );

    public static final List<RegistryKey<Biome>> darkBiomes = List.of(
    );

    //region Init
    public StoneTrollEntity(EntityType<? extends StoneTrollEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 100.0f)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.15f)
                .add(EntityAttributes.FOLLOW_RANGE, 13.0f)
                .add(EntityAttributes.STEP_HEIGHT, 1.25f)
                .add(EntityAttributes.ATTACK_DAMAGE, 10)
                .add(EntityAttributes.ATTACK_SPEED, 0.65f)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(PETRIFYING, PETRIFYING_DURATION);
        builder.add(SLEEPING, false);
        builder.add(SITTING, false);
    }

    @Nullable
    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        if(!this.getEntityWorld().isSkyVisible(this.getBlockPos())) {
            GlobalPos globalPos = GlobalPos.create(this.getEntityWorld().getRegistryKey(), this.getBlockPos());
            this.getBrain().remember(MemoryModuleType.HOME, globalPos);
        }
        this.getBrain().setSchedule(SchedulesAPI.NOCTURNAL);

        return super.initialize(world, difficulty, spawnReason, entityData);
    }

    protected Brain<?> deserializeBrain(Dynamic<?> dynamic) {
        return StoneTrollBrain.create(this, dynamic);
    }

    public Brain<StoneTrollEntity> getBrain() {
        return (Brain<StoneTrollEntity>)super.getBrain();
    }

    public static boolean canSpawn(EntityType<StoneTrollEntity> type, ServerWorldAccess serverWorldAccess, SpawnReason spawnReason, BlockPos blockPos, Random random) {
        return SpawnUtil.canSpawn(blockPos, serverWorldAccess, spawnReason);
    }

    @Override
    public boolean canSpawn(WorldAccess world, SpawnReason spawnReason) {
        return true;
    }

    //endregion

    //region Inventory

    @Override
    public SimpleInventory getInventory() {
        return this.inventory;
    }

    protected ItemStack addItem(ItemStack stack) {
        return this.inventory.addStack(stack);
    }

    protected boolean canInsertIntoInventory(ItemStack stack) {
        return this.inventory.canInsert(stack);
    }

    //endregion

    //region Tick-based methods
    @Override
    protected void mobTick(ServerWorld world) {
        Profiler profiler = Profilers.get();
        profiler.push("stoneTrollBrain");
        this.getBrain().tick(world, this);
        profiler.swap("stoneTrollActivityUpdate");
        StoneTrollBrain.updateActivities(this);
        profiler.pop();

        super.mobTick(world);
    }

    @Override
    public void tickMovement() {
        if(!this.getEntityWorld().isClient()) { // Server side
            if (this.isAlive() && this.getPetrifying() != -1 && this.getEntityWorld().getBiome(this.getBlockPos()).getKey().isPresent()) {
                RegistryKey<Biome> biomeKey = this.getEntityWorld().getBiome(this.getBlockPos()).getKey().get();

                boolean inDaylight = this.isAffectedByDaylight() && !darkBiomes.contains(biomeKey);

                if (inDaylight) {
                    this.setPetrifying(this.getPetrifying() - 1);
                    if(this.getPetrifying() <= 0) {
                        this.turnToStone();
                    }
                    if(this.age % 10 == 0) {
                        this.playSound(SoundEvents.BLOCK_FIRE_AMBIENT, 1.0f, 1.0f);
                    }
                }
                else {
                    this.setPetrifying(PETRIFYING_DURATION);
                }
            }
        }

        if(this.getEntityWorld().isClient()) { // Client side
            setupAnimationStates();

            if(getPetrifying() != -1 && getPetrifying() < PETRIFYING_DURATION && this.age % 3 == 0) {
                this.getEntityWorld().addParticleClient(ParticleTypes.LARGE_SMOKE, this.getX() + ((random.nextFloat() * 2f) - 1f), this.getY() + 1d + random.nextFloat(), this.getZ() + ((random.nextFloat() * 2f) - 1f), random.nextFloat() / 8.0f, 0.2f, random.nextFloat() / 8.0f);
            }
        }

        super.tickMovement();
    }
    //endregion

    //region Sleeping
    @Override
    public boolean isAsleep() {
        return dataTracker.get(SLEEPING);
    }
    @Override
    public void setSleeping(boolean isSleeping) {
        dataTracker.set(SLEEPING, isSleeping);
    }

    @Override
    public void startSleeping() {
        if (this.hasVehicle()) {
            this.stopRiding();
        }

        this.setSleeping(true);
        this.stopSitting();
        this.setVelocity(Vec3d.ZERO);
        this.velocityDirty = true;

        this.brain.forget(MemoryModuleType.WALK_TARGET);
        this.brain.forget(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
    }

    @Override
    public void stopSleeping() {
        this.setSleeping(false);
    }
    //endregion

    //region Sitting
    @Override
    public boolean isSitting() {
        return this.dataTracker.get(SITTING);
    }

    @Override
    public void setSitting(boolean isSitting) {
        this.dataTracker.set(SITTING, isSitting);
    }

    @Override
    public void startSitting() {
        if (this.hasVehicle()) {
            this.stopRiding();
        }

        this.setSitting(true);
        this.setVelocity(Vec3d.ZERO);
        this.velocityDirty = true;

        this.brain.forget(MemoryModuleType.WALK_TARGET);
        this.brain.forget(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
    }

    @Override
    public void stopSitting() {
        this.setSitting(false);
    }
    //endregion

    //region Petrifying
    public void setPetrifying(int petrifying) {
        this.dataTracker.set(PETRIFYING, petrifying);
    }

    public int getPetrifying() {
        return this.dataTracker.get(PETRIFYING);
    }

    public boolean isPetrified() {
        return this.dataTracker.get(PETRIFYING) == -1;
    }

    protected boolean isAffectedByDaylight() {
        if (this.getEntityWorld().isDay() && !this.getEntityWorld().isClient()) {
            if(this.getEntityWorld().getBiome(getBlockPos()).isIn(TagKey.of(RegistryKeys.BIOME, Identifier.of(MiddleEarth.MOD_ID, "is_biome_in_darkness")))){
                return false;
            }
            float f = this.getEntityWorld().getBlockState(getBlockPos()).getAmbientOcclusionLightLevel(getEntityWorld(), getBlockPos());
            BlockPos blockPos = BlockPos.ofFloored(this.getX(), this.getEyeY(), this.getZ());
            return f > 0.5f && this.getEntityWorld().isSkyVisible(blockPos);
        }
        return false;
    }

    public void turnToStone() {
        this.setAiDisabled(true);
        this.convertTo(
                EntitiesME.PETRIFIED_TROLL,
                EntityConversionContext.create(this, true, false),
                troll -> {}
        );
    }

    @Override
    public void onDamaged(DamageSource damageSource) {
        if(!this.isPetrified()) {
            super.onDamaged(damageSource);
        }
    }
    //endregion

    //region Rendering
    private void setupAnimationStates() {
        if(this.isAsleep() && !EntityAnimationUtil.isSequenceAtLastAnim(startSleepingSequence, startSleepingAnimationSequenceStateIdx)) {
            this.startSleepingAnimationSequenceStateIdx = EntityAnimationUtil.playAnimationSequence(startSleepingSequence, startSleepingAnimationSequenceStateIdx, this.age);
            this.wakeUpAnimationState.stop();
        }
        else if (!this.isAsleep() && EntityAnimationUtil.isSequenceRunning(startSleepingSequence)){
            this.startSleepingAnimationSequenceStateIdx = 0;
            this.wakeUpAnimationState.startIfNotRunning(this.age);
            EntityAnimationUtil.stopSequence(startSleepingSequence);
        }

        if(this.isSitting() && !sitDownAnimationState.isRunning()) {
            this.standUpAnimationState.stop();
            sitDownAnimationState.startIfNotRunning(this.age);
        }
        else if(!this.isSitting() && !standUpAnimationState.isRunning() && !this.isAsleep()) {
            standUpAnimationState.startIfNotRunning(this.age);
            sitDownAnimationState.stop();
        }
    }
    //endregion

    @Nullable
    @Override
    public LivingEntity getTarget() {
        return getTargetInBrain();
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putInt("Petrifying", this.getPetrifying());
        view.putBoolean("Sleeping", this.isAsleep());
        view.putBoolean("Sitting", this.isSitting());
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        this.dataTracker.set(PETRIFYING, view.getInt("Petrifying", 0));
        this.dataTracker.set(SLEEPING, view.getBoolean("Sleeping", false));
        this.dataTracker.set(SITTING, view.getBoolean("Sitting", false));
    }
}

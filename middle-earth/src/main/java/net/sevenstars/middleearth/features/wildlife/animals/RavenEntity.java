package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.block.BlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.jetbrains.annotations.Nullable;

// Ravens of Erebor: ambient birds that hop about, peck and take wing when a player comes close.
// Parrot-style flight. A hard cap keeps a few at most around any spot so the sky never fills.
public class RavenEntity extends AnimalEntity implements Flutterer {
    // feathers from the assets repo textures: common dark, black, grey (old) and the rare bald one
    public static final int DARK = 0, BLACK = 1, GREY = 2, BALD = 3;
    private static final int CAP = 4, CAP_RANGE = 48;
    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(RavenEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public final AnimationState idleState = new AnimationState();
    public final AnimationState flyState = new AnimationState();
    // client only: 0 folded .. 1 spread, eased over a few ticks for the heron and thrush wing models
    public float wingOpen, lastWingOpen;

    public RavenEntity(EntityType<? extends AnimalEntity> type, World world) {
        super(type, world);
        moveControl = new FlightMoveControl(this, 10, false);
        setPathfindingPenalty(PathNodeType.DANGER_FIRE, -1.0F);
        setPathfindingPenalty(PathNodeType.DAMAGE_FIRE, -1.0F);
    }

    public static DefaultAttributeContainer.Builder createRavenAttributes() {
        return AnimalEntity.createAnimalAttributes()
            .add(EntityAttributes.MAX_HEALTH, 6.0)
            .add(EntityAttributes.FLYING_SPEED, 0.4)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.2);
    }

    // also used by the thrush and the heron: each kind counts only its own birds against the cap
    public static <T extends RavenEntity> boolean canSpawn(EntityType<T> type, WorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
        if (!MobEntity.canMobSpawn(type, world, reason, pos, random)) return false;
        return world.getEntitiesByType(type, new Box(pos).expand(CAP_RANGE), e -> true).size() < CAP;
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new EscapeDangerGoal(this, 1.25));
        goalSelector.add(2, new FleeEntityGoal<>(this, PlayerEntity.class, 6.0F, 1.0, 1.3));
        goalSelector.add(3, new FlyGoal(this, 1.0));
        goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        goalSelector.add(5, new LookAroundGoal(this));
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        BirdNavigation nav = new BirdNavigation(this, world);
        nav.setCanOpenDoors(false);
        nav.setCanSwim(true);
        return nav;
    }

    @Override
    public void tickMovement() {
        super.tickMovement();
        Vec3d v = getVelocity();
        if (!isOnGround() && v.y < 0.0) setVelocity(v.multiply(1.0, 0.6, 1.0));
    }

    @Override
    public void tick() {
        super.tick();
        if (getEntityWorld().isClient()) {
            flyState.setRunning(isInAir(), age);
            idleState.setRunning(!isInAir(), age);
            lastWingOpen = wingOpen;
            wingOpen = Math.clamp(wingOpen + (isInAir() ? 0.25F : -0.2F), 0.0F, 1.0F);
        }
    }

    @Override
    public boolean isInAir() {
        return !isOnGround();
    }

    @Override
    protected void fall(double heightDifference, boolean onGround, BlockState state, BlockPos landedPosition) {
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity mate) {
        return null;
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, @Nullable EntityData data) {
        int roll = random.nextInt(20);
        dataTracker.set(VARIANT, roll < 9 ? DARK : roll < 17 ? BLACK : roll < 19 ? GREY : BALD);
        return super.initialize(world, difficulty, reason, data);
    }

    public int getVariant() {
        return dataTracker.get(VARIANT);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(VARIANT, DARK);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putInt("Variant", getVariant());
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        dataTracker.set(VARIANT, view.getInt("Variant", DARK));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PARROT_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ENTITY_PARROT_STEP, 0.15F, 0.8F);
    }
}

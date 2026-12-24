package net.sevenstars.of_beasts_and_wild_things.entity.waterfowl;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.WorldAccess;
import net.minecraft.entity.AnimationState;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.AmphibiousSwimNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.event.GameEvent;
import net.sevenstars.of_beasts_and_wild_things.OfBeastsAndWildThings;
import org.jetbrains.annotations.Nullable;

/**
 * Ducks and geese: one rig and one set of animations (the repo goose's), they float, dabble, preen and lay eggs like chickens.
 * Variant 0..wildVariants-1 are the wild colours, the last one is the white farm bird, chosen by the farm_fowl_spawns tag.
 */
public abstract class WaterfowlEntity extends AnimalEntity {
    public static final TagKey<Item> FOOD = TagKey.of(RegistryKeys.ITEM, OfBeastsAndWildThings.id("waterfowl_food"));
    public static final TagKey<Biome> FARM_SPAWNS = TagKey.of(RegistryKeys.BIOME, OfBeastsAndWildThings.id("farm_fowl_spawns"));
    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(WaterfowlEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public final AnimationState swimState = new AnimationState();
    public final AnimationState eatState = new AnimationState();
    public final AnimationState waterEatState = new AnimationState();
    public final AnimationState preenState = new AnimationState();
    public final AnimationState ruffleState = new AnimationState();
    public final AnimationState attackState = new AnimationState();
    private int idleTimer = 100 + this.random.nextInt(200);
    private int idleEnd, attackEnd;
    private int eggLayTime = 6000 + this.random.nextInt(6000);

    protected WaterfowlEntity(EntityType<? extends AnimalEntity> type, World world) {
        super(type, world);
        this.setPathfindingPenalty(PathNodeType.WATER, 0F);
    }

    /** Wild colours come first; the farm (white) variant is always the last. */
    protected abstract int variantCount();

    protected abstract Item egg();

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new EscapeDangerGoal(this, 1.4) {
            @Override
            protected boolean isInDanger() {
                return panics() && super.isInDanger();
            }
        });
        this.goalSelector.add(3, new AnimalMateGoal(this, 1.0));
        this.goalSelector.add(4, new TemptGoal(this, 1.0, stack -> stack.isIn(FOOD), false));
        this.goalSelector.add(5, new FollowParentGoal(this, 1.1));
        this.goalSelector.add(6, new WanderAroundFarGoal(this, 1.0));
        this.goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
        this.goalSelector.add(8, new LookAroundGoal(this));
    }

    /** Whether being hurt sends it running; a goose stands and fights unless young or burning. */
    protected boolean panics() {
        return true;
    }

    /** Wild birds spawn on the banks too, not just on grass. */
    public static boolean canSpawn(EntityType<? extends AnimalEntity> type, WorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
        BlockState below = world.getBlockState(pos.down());
        boolean ground = below.isIn(BlockTags.ANIMALS_SPAWNABLE_ON) || below.isIn(BlockTags.SAND) || below.isIn(BlockTags.DIRT)
            || below.isOf(Blocks.GRAVEL) || below.isOf(Blocks.MUD);
        return ground && isLightLevelValidForNaturalSpawn(world, pos);
    }

    protected static boolean holdsFood(LivingEntity entity) {
        return entity.getMainHandStack().isIn(FOOD) || entity.getOffHandStack().isIn(FOOD);
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new AmphibiousSwimNavigation(this, world);
    }

    @Override
    protected float getBaseWaterMovementSpeedMultiplier() {
        return 1.0F;
    }

    @Override
    public boolean canWalkOnFluid(FluidState state) {
        return state.isIn(FluidTags.WATER);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(VARIANT, 0);
    }

    public int getVariant() {
        return Math.floorMod(this.dataTracker.get(VARIANT), variantCount());
    }

    public void setVariant(int variant) {
        this.dataTracker.set(VARIANT, Math.floorMod(variant, variantCount()));
    }

    @Override
    public void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putInt("Variant", getVariant());
        view.putInt("EggLayTime", eggLayTime);
    }

    @Override
    public void readCustomData(ReadView view) {
        super.readCustomData(view);
        setVariant(view.getInt("Variant", 0));
        eggLayTime = view.getInt("EggLayTime", eggLayTime);
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, @Nullable EntityData data) {
        boolean farm = world.getBiome(this.getBlockPos()).isIn(FARM_SPAWNS);
        setVariant(farm ? variantCount() - 1 : this.random.nextInt(variantCount() - 1));
        return super.initialize(world, difficulty, reason, data);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.isIn(FOOD);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public PassiveEntity createChild(ServerWorld world, PassiveEntity mate) {
        WaterfowlEntity child = ((EntityType<? extends WaterfowlEntity>) this.getType()).create(world, SpawnReason.BREEDING);
        if (child != null)
            child.setVariant(this.random.nextBoolean() || !(mate instanceof WaterfowlEntity other) ? getVariant() : other.getVariant());
        return child;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        // ride on the surface with the lower third of the body under. The lift is proportional to how far the bird
        // sits from that line, so it settles there instead of bobbing; fully under, it rises at the swan's 0.1
        if (this.isTouchingWater()) {
            boolean under = world.getFluidState(this.getBlockPos().up()).isIn(FluidTags.WATER);
            double lift = under ? 0.1 : (this.getFluidHeight(FluidTags.WATER) - this.getHeight() * 0.35) * 0.4;
            this.setVelocity(this.getVelocity().x, MathHelper.clamp(lift, -0.05, 0.1), this.getVelocity().z);
            if (!under) this.setOnGround(true);
        }
        super.mobTick(world);
    }

    @Override
    public void tickMovement() {
        super.tickMovement();
        if (!this.isOnGround() && this.getVelocity().y < 0.0)
            this.setVelocity(this.getVelocity().multiply(1.0, 0.6, 1.0));
        if (this.getEntityWorld() instanceof ServerWorld world && this.isAlive() && !this.isBaby() && --eggLayTime <= 0) {
            this.playSound(SoundEvents.ENTITY_CHICKEN_EGG, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
            this.dropItem(world, egg());
            this.emitGameEvent(GameEvent.ENTITY_PLACE);
            eggLayTime = 6000 + this.random.nextInt(6000);
        }
        if (this.getEntityWorld().isClient()) animate();
    }

    private void animate() {
        if (this.isTouchingWater()) swimState.startIfNotRunning(this.age);
        else swimState.stop();

        if (this.age >= attackEnd) attackState.stop();
        if (this.age >= idleEnd) {
            eatState.stop();
            waterEatState.stop();
            preenState.stop();
            ruffleState.stop();
        }
        boolean still = this.limbAnimator.getSpeed() < 0.05F && !attackState.isRunning();
        if (still && --idleTimer <= 0) {
            idleTimer = 120 + this.random.nextInt(240);
            if (this.isTouchingWater()) play(waterEatState, 40);
            else switch (this.random.nextInt(4)) {
                case 0, 1 -> play(eatState, 70);
                case 2 -> play(preenState, 75);
                default -> play(ruffleState, 22);
            }
        } else if (!still && this.age < idleEnd) {
            idleEnd = this.age;
        }
    }

    private void play(AnimationState state, int ticks) {
        state.start(this.age);
        idleEnd = this.age + ticks;
    }

    @Override
    public void handleStatus(byte status) {
        if (status == EntityStatuses.PLAY_ATTACK_SOUND) {
            attackState.start(this.age);
            attackEnd = this.age + 25;
            idleEnd = this.age;
        } else super.handleStatus(status);
    }
}

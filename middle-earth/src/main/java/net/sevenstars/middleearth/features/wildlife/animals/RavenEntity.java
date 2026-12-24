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
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.chunk.ProtoChunk;
import org.jetbrains.annotations.Nullable;
import net.sevenstars.middleearth.entity.EntityTypeTagsME;

import java.util.EnumSet;

// Ravens of Erebor: ambient birds that crow-hop about on the ground, roost in tree tops and on branches, and take
// wing when a player comes close. Parrot-style flight. A hard cap keeps a few at most around any spot so the sky
// never fills. Always adults: they don't breed and the models have no young form.
public class RavenEntity extends AnimalEntity implements Flutterer {
    // feathers from the assets repo textures: common dark, black, grey (old) and the rare bald one
    public static final int DARK = 0, BLACK = 1, GREY = 2, BALD = 3;
    private static final int CAP = 4, CAP_RANGE = 48;
    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(RavenEntity.class, TrackedDataHandlerRegistry.INTEGER);
    // Airborne push at speed 1.0, divided by the bird's flying speed: about 9 blocks a second cruising.
    // Vanilla's fixed push tops out under 2 blocks a second, slower than a walking player
    private static final float CRUISE_PUSH = 0.04F, BRAKE_RANGE = 6.0F;
    // Crow hop: a two-footed bound of about 0.4 blocks and a quarter block of lift, then a pause
    private static final double HOP_PUSH = 0.095, HOP_LIFT = 0.16, STEP_LIFT = 0.42;
    private static final int HOP_TICKS = 14;
    private static final byte HOP_STATUS = 77;

    public final AnimationState idleState = new AnimationState();
    public final AnimationState flyState = new AnimationState();
    public final AnimationState hopState = new AnimationState();
    private int hopAge = -HOP_TICKS, hopPause;
    // set while the forage goal runs; ground travel then goes by hops instead of a slide
    @Nullable
    private Vec3d hopTarget;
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
        if (world instanceof ChunkRegion region) return countGenerated(type, region, pos, CAP_RANGE) < CAP;
        return world.getEntitiesByType(type, new Box(pos).expand(CAP_RANGE), e -> true).size() < CAP;
    }

    // While a chunk generates, its entities exist only as saved data in the proto chunks, so they are counted there
    static int countGenerated(EntityType<?> type, ChunkRegion region, BlockPos pos, int range) {
        String id = EntityType.getId(type).toString();
        ChunkPos center = new ChunkPos(pos);
        int radius = range >> 4, count = 0;
        for (int x = center.x - radius; x <= center.x + radius; x++)
            for (int z = center.z - radius; z <= center.z + radius; z++) {
                if (!region.isChunkLoaded(x, z) || !(region.getChunk(x, z) instanceof ProtoChunk chunk)) continue;
                for (NbtCompound entity : chunk.getEntities())
                    if (id.equals(entity.getString("id", ""))) count++;
            }
        return count;
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new EscapeDangerGoal(this, 1.25));
        goalSelector.add(2, new FleeEntityGoal<>(this, PlayerEntity.class, 6.0F, 1.0, 1.3));
        goalSelector.add(2, new FleeEntityGoal<>(this, LivingEntity.class, 6.0F, 1.0, 1.3, living -> living.getType().isIn(EntityTypeTagsME.WILD_PREDATORS)));
        goalSelector.add(3, new RoostGoal(this));
        goalSelector.add(4, new ForageGoal(this));
        goalSelector.add(5, new FlyGoal(this, 1.0));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        goalSelector.add(7, new LookAroundGoal(this));
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        // vanilla only takes targets standing on a solid block, so flee, panic and wander never found one in the open
        BirdNavigation nav = new BirdNavigation(this, world) {
            @Override
            public boolean isValidPosition(BlockPos pos) {
                return this.world.getBlockState(pos).getCollisionShape(this.world, pos).isEmpty()
                    && !this.world.getFluidState(pos).isIn(FluidTags.LAVA);
            }
        };
        nav.setCanOpenDoors(false);
        nav.setCanSwim(true);
        return nav;
    }

    @Override
    public void tickMovement() {
        super.tickMovement();
        Vec3d v = getVelocity();
        if (isInAir() && v.y < 0.0) setVelocity(v.multiply(1.0, 0.6, 1.0));
    }

    // The push eases off over the last few blocks to the move target, so a fast bird lands instead of circling
    @Override
    protected float getOffGroundSpeed() {
        if (!isInAir()) return super.getOffGroundSpeed();
        float push = CRUISE_PUSH / (float) Math.max(0.1, getAttributeValue(EntityAttributes.FLYING_SPEED));
        if (moveControl.isMoving()) {
            double dx = moveControl.getTargetX() - getX(), dy = moveControl.getTargetY() - getY(), dz = moveControl.getTargetZ() - getZ();
            push *= (float) Math.clamp(Math.sqrt(dx * dx + dy * dy + dz * dz) / BRAKE_RANGE, 0.3, 1.0);
        }
        return push;
    }

    @Override
    public void travel(Vec3d input) {
        if (hopTarget == null || isTouchingWater()) {
            super.travel(input);
            return;
        }
        if (isOnGround() && --hopPause <= 0) hop();
        super.travel(Vec3d.ZERO);
    }

    private void hop() {
        double dx = hopTarget.x - getX(), dz = hopTarget.z - getZ(), d = Math.sqrt(dx * dx + dz * dz);
        if (d < 0.05) return;
        dx /= d;
        dz /= d;
        float yaw = (float) (MathHelper.atan2(dz, dx) * MathHelper.DEGREES_PER_RADIAN) - 90.0F;
        setYaw(yaw);
        setBodyYaw(yaw);
        BlockPos ahead = BlockPos.ofFloored(getX() + dx * 0.6, getY() + 0.5, getZ() + dz * 0.6);
        boolean step = !getEntityWorld().getBlockState(ahead).getCollisionShape(getEntityWorld(), ahead).isEmpty();
        double push = Math.min(HOP_PUSH, d / 4.0);
        setVelocity(dx * push, step ? STEP_LIFT : HOP_LIFT, dz * push);
        // now and then a quick double hop
        hopPause = random.nextInt(4) == 0 ? 1 : 6 + random.nextInt(9);
        hopAge = age;
        getEntityWorld().sendEntityStatus(this, HOP_STATUS);
    }

    @Override
    public void handleStatus(byte status) {
        if (status == HOP_STATUS) {
            hopAge = age;
            hopState.start(age);
        } else super.handleStatus(status);
    }

    private boolean isHopping() {
        return age - hopAge < HOP_TICKS;
    }

    @Override
    public void tick() {
        super.tick();
        if (getEntityWorld().isClient()) {
            flyState.setRunning(isInAir(), age);
            idleState.setRunning(!isInAir(), age);
            if (age - hopAge > 7) hopState.stop();
            lastWingOpen = wingOpen;
            wingOpen = Math.clamp(wingOpen + (isInAir() ? 0.25F : -0.2F), 0.0F, 1.0F);
        }
    }

    // a hop leaves the ground only briefly: it doesn't count as flight, so the wings stay folded
    @Override
    public boolean isInAir() {
        return !isOnGround() && !isHopping();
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
        return super.initialize(world, difficulty, reason, data == null ? new PassiveData(false) : data);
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
        if (isBaby()) setBaby(false);
    }

    // placeholder calls until the birds get their own: the parrot's, pitched per kind
    protected float callPitch() {
        return 0.6F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_PARROT_AMBIENT;
    }

    @Override
    public float getSoundPitch() {
        return super.getSoundPitch() * callPitch();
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

    private static boolean isTreeBlock(BlockState state) {
        return state.isIn(BlockTags.LEAVES) || state.isIn(BlockTags.LOGS);
    }

    // Short walks over open ground, by crow hops. Never from a perch, in water or toward a ledge
    private static class ForageGoal extends Goal {
        private final RavenEntity raven;
        @Nullable
        private Vec3d target;
        private int ticks;

        ForageGoal(RavenEntity raven) {
            this.raven = raven;
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            if (!raven.isOnGround() || raven.isTouchingWater() || raven.getRandom().nextInt(toGoalTicks(60)) != 0) return false;
            World world = raven.getEntityWorld();
            if (isTreeBlock(world.getBlockState(raven.getBlockPos().down()))) return false;
            target = findSpot(world);
            return target != null;
        }

        @Nullable
        private Vec3d findSpot(World world) {
            Random random = raven.getRandom();
            for (int i = 0; i < 6; i++) {
                int x = raven.getBlockX() + random.nextInt(11) - 5, z = raven.getBlockZ() + random.nextInt(11) - 5;
                if (Math.abs(x - raven.getBlockX()) + Math.abs(z - raven.getBlockZ()) < 2 || !world.isChunkLoaded(x >> 4, z >> 4)) continue;
                int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (Math.abs(y - raven.getBlockY()) > 1) continue;
                BlockPos ground = new BlockPos(x, y - 1, z);
                BlockState state = world.getBlockState(ground);
                if (isTreeBlock(state) || !state.getFluidState().isEmpty() || !world.getFluidState(ground.up()).isEmpty()) continue;
                return new Vec3d(x + 0.5, y, z + 0.5);
            }
            return null;
        }

        @Override
        public void start() {
            ticks = 0;
            raven.hopTarget = target;
            raven.hopPause = 4 + raven.getRandom().nextInt(6);
        }

        @Override
        public boolean shouldContinue() {
            if (target == null || ticks >= 200 || raven.isTouchingWater() || !raven.isOnGround() && !raven.isHopping()) return false;
            double dx = target.x - raven.getX(), dz = target.z - raven.getZ();
            return dx * dx + dz * dz > 0.12;
        }

        @Override
        public void tick() {
            ticks++;
        }

        @Override
        public void stop() {
            raven.hopTarget = null;
            target = null;
        }
    }

    // Perches in a tree top or on a branch: now and then by day for a minute or less, and from dusk until morning
    private static class RoostGoal extends Goal {
        private static final int RANGE = 20;
        private final RavenEntity raven;
        @Nullable
        private BlockPos perch;
        private int ticks, sitTicks, cooldown;
        private boolean settled;

        RoostGoal(RavenEntity raven) {
            this.raven = raven;
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            boolean night = raven.getEntityWorld().isNight();
            if (raven.isTouchingWater() || raven.getRandom().nextInt(toGoalTicks(night ? 20 : 400)) != 0) return false;
            perch = findPerch();
            return perch != null;
        }

        // Samples columns around the bird. A tree top is the top of a column standing 3+ blocks over the ground;
        // a branch is a log lower in the column with two free blocks above it. Higher perches score better
        @Nullable
        private BlockPos findPerch() {
            World world = raven.getEntityWorld();
            Random random = raven.getRandom();
            BlockPos.Mutable pos = new BlockPos.Mutable();
            BlockPos best = null;
            double bestScore = 0.0;
            for (int i = 0; i < 24; i++) {
                int x = raven.getBlockX() + random.nextInt(2 * RANGE + 1) - RANGE, z = raven.getBlockZ() + random.nextInt(2 * RANGE + 1) - RANGE;
                if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
                int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) - 1;
                if (Math.abs(top - raven.getBlockY()) > 24) continue;
                int ground = top;
                while (ground > top - 32) {
                    BlockState state = world.getBlockState(pos.set(x, ground, z));
                    if (!state.isAir() && !isTreeBlock(state)) break;
                    ground--;
                }
                if (top - ground < 3) continue;
                for (int y = top; y >= ground + 3; y--) {
                    boolean branch = y < top && world.getBlockState(pos.set(x, y, z)).isIn(BlockTags.LOGS)
                        && world.getBlockState(pos.set(x, y + 1, z)).isAir() && world.getBlockState(pos.set(x, y + 2, z)).isAir();
                    if (y != top && !branch) continue;
                    double score = y - ground + random.nextDouble() * 8.0;
                    if (score > bestScore) {
                        bestScore = score;
                        best = new BlockPos(x, y, z);
                    }
                }
            }
            return best;
        }

        @Override
        public void start() {
            ticks = 0;
            settled = false;
            sitTicks = 400 + raven.getRandom().nextInt(800);
            flyToPerch();
        }

        private void flyToPerch() {
            raven.getNavigation().startMovingTo(perch.getX() + 0.5, perch.getY() + 1.1, perch.getZ() + 0.5, 1.0);
        }

        @Override
        public boolean shouldContinue() {
            if (perch == null || raven.isTouchingWater()) return false;
            if (!settled) return ticks < 600;
            return (sitTicks > 0 || raven.getEntityWorld().isNight()) && raven.getBlockPos().getSquaredDistance(perch.up()) <= 2.0;
        }

        @Override
        public void tick() {
            ticks++;
            if (settled) {
                sitTicks--;
                return;
            }
            Vec3d top = Vec3d.ofBottomCenter(perch.up());
            double d = raven.getEntityPos().squaredDistanceTo(top);
            if (d < 1.5) {
                // close enough: drop the path and drift onto the perch
                raven.getNavigation().stop();
                Vec3d v = raven.getVelocity();
                raven.setVelocity((top.x - raven.getX()) * 0.2, v.y, (top.z - raven.getZ()) * 0.2);
                if (raven.isOnGround()) settled = true;
            } else if (raven.getNavigation().isIdle() && ticks % 20 == 0) flyToPerch();
        }

        @Override
        public void stop() {
            raven.getNavigation().stop();
            perch = null;
            // counted down in canStart, which runs every other tick: about 15-45 s
            cooldown = 150 + raven.getRandom().nextInt(300);
        }
    }
}

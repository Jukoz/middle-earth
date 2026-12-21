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
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * The isopod (nameless_thing_3), the common deep scavenger. It clings to ceilings and drops onto players passing
 * beneath, eats scraps lying about, curls into a ball when hit or rushed, and climbs back up to a ceiling when idle.
 * One in four carries a mushroom growth; the firecap and ghostcap ones glow faintly.
 */
public class IsopodEntity extends HostileEntity {
    public static final int NO_MUSHROOM = 0, BOLETE = 1, AMANITA = 2, FIRECAP = 3, GHOSTCAP = 4;
    private static final TrackedData<Integer> COLOR = DataTracker.registerData(IsopodEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> MUSHROOM = DataTracker.registerData(IsopodEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> CLINGING = DataTracker.registerData(IsopodEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> CURLED = DataTracker.registerData(IsopodEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> CLIMBING = DataTracker.registerData(IsopodEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private static final int CURL_TICKS = 100, CURL_COOLDOWN = 200, FIGHT_TICKS = 400, DROP_WIDTH = 2, DROP_DEPTH = 10;
    private static final float DROP_DAMAGE = 4;

    public final AnimationState curlState = new AnimationState();

    private boolean dropping;
    private int fightTicks, curlCooldown, idleTicks;

    public IsopodEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
            .add(EntityAttributes.MAX_HEALTH, 12.0)
            .add(EntityAttributes.ARMOR, 4.0)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.22)
            .add(EntityAttributes.ATTACK_DAMAGE, 3.0)
            .add(EntityAttributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new CurledGoal(this));
        goalSelector.add(2, new FrearEntity.SlowMeleeGoal(this, 1.2, 20));
        goalSelector.add(3, new ScavengeGoal(this));
        goalSelector.add(4, new CeilingGoal(this));
        goalSelector.add(5, new WanderAroundGoal(this, 0.8));
        goalSelector.add(6, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new SpiderNavigation(this, world);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(COLOR, 0);
        builder.add(MUSHROOM, NO_MUSHROOM);
        builder.add(CLINGING, false);
        builder.add(CURLED, 0);
        builder.add(CLIMBING, false);
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, @Nullable EntityData data) {
        dataTracker.set(COLOR, random.nextInt(4));
        dataTracker.set(MUSHROOM, random.nextInt(4) == 0 ? 1 + random.nextInt(4) : NO_MUSHROOM);
        return super.initialize(world, difficulty, reason, data);
    }

    public int color() {
        return dataTracker.get(COLOR);
    }

    public int mushroom() {
        return dataTracker.get(MUSHROOM);
    }

    public boolean clinging() {
        return dataTracker.get(CLINGING);
    }

    public boolean curled() {
        return dataTracker.get(CURLED) > 0;
    }

    public void setClinging(boolean cling) {
        dataTracker.set(CLINGING, cling);
        setNoGravity(cling);
        if (cling) {
            setVelocity(Vec3d.ZERO);
            getNavigation().stop();
        }
    }

    @Override
    public boolean isClimbing() {
        return dataTracker.get(CLIMBING);
    }

    @Override
    public void tick() {
        super.tick();
        World world = getEntityWorld();
        if (world.isClient()) {
            curlState.setRunning(curled(), age);
            return;
        }
        dataTracker.set(CLIMBING, horizontalCollision && !curled());
        if (clinging()) {
            setVelocity(Vec3d.ZERO);
            BlockPos ceiling = BlockPos.ofFloored(getX(), getBoundingBox().maxY + 0.1, getZ());
            if (!world.getBlockState(ceiling).isSolidBlock(world, ceiling)) setClinging(false);
        }
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        int curl = dataTracker.get(CURLED);
        if (curl > 0) {
            dataTracker.set(CURLED, curl >= CURL_TICKS ? 0 : curl + 1);
            if (curl >= CURL_TICKS) curlCooldown = CURL_COOLDOWN;
        } else if (curlCooldown > 0) {
            curlCooldown--;
        }
        if (fightTicks > 0 && --fightTicks == 0 && getAttacker() == null) setTarget(null);
        if (clinging() && age % 5 == 0) watchBelow(world);
        if (dropping) {
            for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(0.2), p -> !p.isSpectator())) {
                Deep.hit(world, this, player, DeepCreatures.ISOPOD_DAMAGE, DROP_DAMAGE);
                dropping = false;
                setTarget(player);
                fightTicks = FIGHT_TICKS;
            }
            if (isOnGround()) dropping = false;
        }
        if (!curled() && curlCooldown == 0 && age % 5 == 0) {
            for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(3), p -> p.isSprinting() && !p.isSpectator())) {
                curl();
                break;
            }
        }
        idleTicks = getTarget() == null && getNavigation().isIdle() ? idleTicks + 1 : 0;
    }

    private void watchBelow(ServerWorld world) {
        Box below = new Box(getX() - DROP_WIDTH, getY() - DROP_DEPTH, getZ() - DROP_WIDTH, getX() + DROP_WIDTH, getY(), getZ() + DROP_WIDTH);
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, below, p -> !p.isSpectator() && !p.isCreative())) {
            if (!canSee(player)) continue;
            setClinging(false);
            dropping = true;
            playSound(DeepCreatures.ISOPOD_HISS, 1.0F, 1.1F);
            return;
        }
    }

    public void curl() {
        if (curled()) return;
        dataTracker.set(CURLED, 1);
        getNavigation().stop();
        playSound(DeepCreatures.ISOPOD_HISS, 0.8F, 1.0F);
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (clinging()) setClinging(false);
        if (curled()) amount *= 0.2F;
        else if (curlCooldown == 0) curl();
        boolean hurt = super.damage(world, source, amount);
        if (hurt) fightTicks = FIGHT_TICKS;
        return hurt;
    }

    @Override
    public boolean tryAttack(ServerWorld world, Entity target) {
        return Deep.hit(world, this, target, DeepCreatures.ISOPOD_DAMAGE, (float) getAttributeValue(EntityAttributes.ATTACK_DAMAGE));
    }

    @Override
    public boolean handleFallDamage(double fallDistance, float damagePerDistance, DamageSource source) {
        return false;
    }

    @Override
    protected void dropLoot(ServerWorld world, DamageSource source, boolean causedByPlayer) {
        Item drop = switch (mushroom()) {
            case BOLETE -> Items.BROWN_MUSHROOM;
            case AMANITA -> Items.RED_MUSHROOM;
            case FIRECAP -> Registries.ITEM.get(MiddleEarth.id("deep_firecap"));
            case GHOSTCAP -> Registries.ITEM.get(MiddleEarth.id("ghostshroom"));
            default -> Items.AIR;
        };
        if (drop != Items.AIR) dropStack(world, new ItemStack(drop, 1 + random.nextInt(2)));
    }

    static boolean edible(ItemStack stack) {
        return stack.isOf(Items.ROTTEN_FLESH) || stack.isOf(Items.BONE) || stack.isOf(Items.SPIDER_EYE) || stack.isIn(ItemTags.MEAT);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putInt("Color", color());
        view.putInt("Mushroom", mushroom());
        view.putBoolean("Clinging", clinging());
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        dataTracker.set(COLOR, view.getInt("Color", 0));
        dataTracker.set(MUSHROOM, view.getInt("Mushroom", NO_MUSHROOM));
        setClinging(view.getBoolean("Clinging", false));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return DeepCreatures.ISOPOD_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DeepCreatures.ISOPOD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DeepCreatures.ISOPOD_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(DeepCreatures.ISOPOD_STEP, 0.3F, 1.0F);
    }

    @Override
    public float getSoundPitch() {
        return 0.95F + random.nextFloat() * 0.1F;
    }

    private static class CurledGoal extends Goal {
        private final IsopodEntity isopod;

        CurledGoal(IsopodEntity isopod) {
            this.isopod = isopod;
            setControls(EnumSet.of(Control.MOVE, Control.JUMP, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            return isopod.curled() || isopod.clinging();
        }

        @Override
        public void start() {
            isopod.getNavigation().stop();
        }
    }

    private static class ScavengeGoal extends Goal {
        private final IsopodEntity isopod;
        private ItemEntity food;

        ScavengeGoal(IsopodEntity isopod) {
            this.isopod = isopod;
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            if (isopod.getTarget() != null || isopod.age % 20 != 0) return false;
            var found = isopod.getEntityWorld().getEntitiesByClass(ItemEntity.class, isopod.getBoundingBox().expand(12), i -> edible(i.getStack()));
            food = found.isEmpty() ? null : found.getFirst();
            return food != null;
        }

        @Override
        public boolean shouldContinue() {
            return food.isAlive() && isopod.getTarget() == null;
        }

        @Override
        public void start() {
            isopod.getNavigation().startMovingTo(food, 1.0);
        }

        @Override
        public void tick() {
            if (isopod.squaredDistanceTo(food) < 1.5) {
                food.getStack().decrement(1);
                if (food.getStack().isEmpty()) food.discard();
                isopod.heal(2);
                isopod.playSound(SoundEvents.ENTITY_GENERIC_EAT.value(), 0.6F, 0.7F);
            } else if (isopod.getNavigation().isIdle()) {
                isopod.getNavigation().startMovingTo(food, 1.0);
            }
        }
    }

    // when idle it finds a wall with a ceiling above, climbs it and clings there
    private static class CeilingGoal extends Goal {
        private final IsopodEntity isopod;
        private BlockPos foot;

        CeilingGoal(IsopodEntity isopod) {
            this.isopod = isopod;
            setControls(EnumSet.of(Control.MOVE, Control.JUMP));
        }

        @Override
        public boolean canStart() {
            if (isopod.idleTicks < 200 || isopod.clinging() || isopod.curled() || isopod.random.nextInt(40) != 0) return false;
            foot = findWallFoot();
            return foot != null;
        }

        @Override
        public boolean shouldContinue() {
            return !isopod.clinging() && isopod.getTarget() == null && !isopod.curled();
        }

        @Override
        public void start() {
            isopod.getNavigation().startMovingTo(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, 1.0);
        }

        @Override
        public void tick() {
            World world = isopod.getEntityWorld();
            if (isopod.horizontalCollision) isopod.setVelocity(isopod.getVelocity().x, 0.2, isopod.getVelocity().z);
            BlockPos head = BlockPos.ofFloored(isopod.getX(), isopod.getBoundingBox().maxY + 0.1, isopod.getZ());
            if (world.getBlockState(head).isSolidBlock(world, head) && !isopod.isOnGround()) {
                isopod.setClinging(true);
            } else if (isopod.getNavigation().isIdle() && !isopod.horizontalCollision) {
                isopod.getNavigation().startMovingTo(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, 1.0);
            }
        }

        // an air spot beside a wall, with a ceiling no more than 8 blocks up
        @Nullable
        private BlockPos findWallFoot() {
            World world = isopod.getEntityWorld();
            BlockPos start = isopod.getBlockPos();
            for (int i = 0; i < 12; i++) {
                BlockPos pos = start.add(isopod.random.nextInt(13) - 6, isopod.random.nextInt(5) - 2, isopod.random.nextInt(13) - 6);
                if (!world.isAir(pos) || !world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) continue;
                boolean wall = false;
                for (Direction d : Direction.Type.HORIZONTAL) wall |= world.getBlockState(pos.offset(d)).isSolidBlock(world, pos.offset(d));
                if (!wall) continue;
                for (int up = 2; up <= 8; up++) {
                    BlockPos above = pos.up(up);
                    if (world.getBlockState(above).isSolidBlock(world, above)) return pos;
                    if (!world.isAir(above)) break;
                }
            }
            return null;
        }
    }
}

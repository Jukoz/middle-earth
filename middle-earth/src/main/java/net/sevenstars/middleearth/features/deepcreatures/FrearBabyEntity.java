package net.sevenstars.middleearth.features.deepcreatures;

import net.minecraft.block.BlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Frear babies (nameless_thing_2): fluttering flocks in the big deep caverns. They pluck placed torches and carry them
 * off, dropping them somewhere else after about a minute. They never attack and scatter when hit.
 */
public class FrearBabyEntity extends PathAwareEntity implements Flutterer {
    private static final int SEARCH = 16, CARRY_TICKS = 1200, FLEE_TICKS = 60, FLOCK_RANGE = 10;
    private static final double SPEED = 0.06, MAX_SPEED = 0.35;

    @Nullable private Vec3d goal;
    @Nullable private BlockPos torch;
    private int carryTicks, fleeTicks, retarget;

    public FrearBabyEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        setNoGravity(true);
        setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0F);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
            .add(EntityAttributes.MAX_HEALTH, 4.0)
            .add(EntityAttributes.FLYING_SPEED, 0.4)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.25);
    }

    public boolean carrying() {
        return !getMainHandStack().isEmpty();
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (carrying() && ++carryTicks > CARRY_TICKS) {
            dropStack(world, getMainHandStack().copy());
            equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            carryTicks = 0;
        }
        if (fleeTicks > 0) fleeTicks--;
        if (--retarget <= 0 || goal == null || goal.squaredDistanceTo(getEntityPos()) < 1.5) {
            retarget = 20 + random.nextInt(20);
            goal = pickGoal(world);
        }
        if (torch != null && !carrying() && squaredDistanceTo(Vec3d.ofCenter(torch)) < 1.6) steal(world);
        steer();
    }

    private Vec3d pickGoal(ServerWorld world) {
        Vec3d here = getEntityPos();
        if (fleeTicks > 0 || carrying()) {
            torch = null;
            return clear(world, here.add(random.nextGaussian() * 14, random.nextGaussian() * 3, random.nextGaussian() * 14));
        }
        torch = findTorch(world);
        if (torch != null) return Vec3d.ofCenter(torch);
        List<FrearBabyEntity> flock = world.getEntitiesByClass(FrearBabyEntity.class, getBoundingBox().expand(FLOCK_RANGE), b -> b != this);
        Vec3d center = here;
        if (!flock.isEmpty()) {
            center = Vec3d.ZERO;
            for (FrearBabyEntity b : flock) center = center.add(b.getEntityPos());
            center = center.multiply(1.0 / flock.size());
        }
        return clear(world, center.add(random.nextGaussian() * 6, random.nextGaussian() * 2, random.nextGaussian() * 6));
    }

    // a point in open air, kept a couple of blocks above the floor
    private Vec3d clear(ServerWorld world, Vec3d point) {
        BlockPos pos = BlockPos.ofFloored(point);
        for (int i = 0; i < 6 && !world.isAir(pos); i++) pos = pos.up();
        if (!world.isAir(pos)) return getEntityPos();
        int above = 0;
        BlockPos.Mutable m = pos.mutableCopy();
        while (above < 4 && world.isAir(m.move(0, -1, 0))) above++;
        if (above < 2) pos = pos.up(2 - above);
        return Vec3d.ofCenter(pos);
    }

    // the nearest placed torch that no other baby is already at
    @Nullable
    private BlockPos findTorch(ServerWorld world) {
        for (BlockPos pos : BlockPos.iterateOutwards(getBlockPos(), SEARCH, 8, SEARCH)) {
            if (world.getBlockState(pos).isIn(DeepCreatures.STEALABLE_TORCHES)
                    && world.getEntitiesByClass(FrearBabyEntity.class, new Box(pos).expand(1.5), b -> b != this).isEmpty()) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private void steal(ServerWorld world) {
        BlockState state = world.getBlockState(torch);
        if (state.isIn(DeepCreatures.STEALABLE_TORCHES)) {
            world.removeBlock(torch, false);
            equipStack(EquipmentSlot.MAINHAND, new ItemStack(state.getBlock().asItem()));
            playSound(SoundEvents.ENTITY_ITEM_PICKUP, 0.6F, 0.6F);
            carryTicks = 0;
        }
        torch = null;
        retarget = 0;
    }

    private void steer() {
        if (goal == null) return;
        Vec3d to = goal.subtract(getEntityPos());
        Vec3d v = getVelocity().multiply(0.9).add(to.normalize().multiply(SPEED * (fleeTicks > 0 ? 1.6 : 1.0)));
        if (v.length() > MAX_SPEED) v = v.normalize().multiply(MAX_SPEED);
        setVelocity(v);
        setYaw(FrearEntity.yawTo(this, getEntityPos().add(v)));
        bodyYaw = getYaw();
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        boolean hurt = super.damage(world, source, amount);
        if (hurt) {
            fleeTicks = FLEE_TICKS;
            retarget = 0;
            for (FrearBabyEntity b : world.getEntitiesByClass(FrearBabyEntity.class, getBoundingBox().expand(FLOCK_RANGE), b -> b != this)) {
                b.fleeTicks = FLEE_TICKS;
                b.retarget = 0;
            }
        }
        return hurt;
    }

    @Override
    protected void fall(double heightDifference, boolean onGround, BlockState state, BlockPos landedPosition) {
    }

    @Override
    public boolean isInAir() {
        return !isOnGround();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushAway(Entity entity) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return random.nextInt(3) == 0 ? SoundEvents.ENTITY_BAT_AMBIENT : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_BAT_DEATH;
    }

    @Override
    public float getSoundPitch() {
        return 0.55F + random.nextFloat() * 0.1F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.3F;
    }
}

package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.FuzzyTargeting;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import net.sevenstars.middleearth.entity.EntityTypeTagsME;

// Grey heron: stands still in the shallows for long spells, steps slowly along the shore and
// flies off when a player comes within ten blocks. Shares the ravens' flight and spawn cap.
public class HeronEntity extends RavenEntity {
    public HeronEntity(EntityType<? extends AnimalEntity> type, World world) {
        super(type, world);
        setPathfindingPenalty(PathNodeType.WATER, 0.0F);
    }

    public static DefaultAttributeContainer.Builder createHeronAttributes() {
        return createRavenAttributes()
            .add(EntityAttributes.MAX_HEALTH, 10.0)
            .add(EntityAttributes.FLYING_SPEED, 0.5)
            .add(EntityAttributes.MOVEMENT_SPEED, 0.18);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new EscapeDangerGoal(this, 1.4));
        goalSelector.add(2, new FleeEntityGoal<>(this, PlayerEntity.class, 10.0F, 1.2, 1.6));
        goalSelector.add(2, new FleeEntityGoal<>(this, LivingEntity.class, 10.0F, 1.2, 1.6, living -> living.getType().isIn(EntityTypeTagsME.WILD_PREDATORS)));
        goalSelector.add(3, new WadeGoal(this));
        goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 12.0F));
        goalSelector.add(5, new LookAroundGoal(this));
    }

    // Anything airborne gets a fixed push that tops out near 4 m/s, whatever its flying speed. A heron cruises at
    // 10-13 m/s: this push takes it to about 11 m/s when fleeing at full speed and about 8 m/s otherwise
    @Override
    protected float getOffGroundSpeed() {
        return isInAir() ? 0.062F : super.getOffGroundSpeed();
    }

    // stands in water up to a block deep; only deeper water makes it swim
    @Override
    public double getSwimHeight() {
        return 1.0;
    }

    @Override
    protected float callPitch() {
        return 0.45F;
    }

    @Override
    public int getMinAmbientSoundDelay() {
        return 400;
    }

    // Walks rather than flies: the wander target is dropped to the ground below it, shallows allowed
    private static class WadeGoal extends WanderAroundGoal {
        WadeGoal(HeronEntity heron) {
            super(heron, 0.6, 200);
        }

        @Nullable
        @Override
        protected Vec3d getWanderTarget() {
            Vec3d target = FuzzyTargeting.find(mob, 8, 4);
            if (target == null) return null;
            World world = mob.getEntityWorld();
            BlockPos.Mutable pos = BlockPos.ofFloored(target).mutableCopy();
            for (int i = 0; i < 8 && world.getBlockState(pos.down()).getCollisionShape(world, pos.down()).isEmpty(); i++)
                pos.move(0, -1, 0);
            if (world.getBlockState(pos.down()).getCollisionShape(world, pos.down()).isEmpty()) return null;
            if (world.getFluidState(pos.up()).isIn(FluidTags.WATER) || world.getFluidState(pos).isIn(FluidTags.LAVA)) return null;
            return Vec3d.ofBottomCenter(pos);
        }
    }
}

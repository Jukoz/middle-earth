package net.sevenstars.middleearth.features.npcs.pathing;

import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.shape.VoxelShape;

// Vanilla hops whenever the feet are in a block with a shape above them, wanted or not; this one hops only to rise more than a step and climbs by its own jump
public class NpcMoveControl extends MoveControl {
    // Slows down to step off a ledge onto a ladder, or it overshoots. Real speed is the square of this, a quarter
    private static final double SLOW = 0.5;
    // Off the ground a walk counts for a fiftieth, and vanilla stops any speed under 0.003 a tick: a slow walker would never drift off a ladder's top
    private static final float DRIFT = 0.2f;

    public NpcMoveControl(MobEntity entity) {
        super(entity);
    }

    // Vanilla's walk, without its hop for a shape in the feet's cell: up a ladder on the way down, over a fire guard's leaf into the fire
    @Override
    public void tick() {
        if(state != State.MOVE_TO) {
            super.tick();
            return;
        }
        state = State.WAIT;
        aimAtRoomMiddle();
        double dx = targetX - entity.getX();
        double dy = targetY - entity.getY();
        double dz = targetZ - entity.getZ();
        double flat = dx * dx + dz * dz;
        // Up a ladder it climbs by jumping; elsewhere it hops only to rise more than a step, once close, as vanilla does
        if(entity.isClimbing() ? dy > 0 : dy > entity.getStepHeight() && flat < Math.max(1, entity.getWidth()))
            entity.getJumpControl().setActive();
        // No vertical term: a walker above its target is there when it is over it
        if(flat < 2.5E-7) {
            entity.setForwardSpeed(0);
            return;
        }
        entity.setYaw(wrapDegrees(entity.getYaw(), (float) (MathHelper.atan2(dz, dx) * 180 / Math.PI) - 90, 90));
        boolean slow = entity.isOnGround() && dy < -entity.getStepHeight() && flat < 1 && ontoLadder();
        entity.setMovementSpeed((float) (speed * (slow ? SLOW : 1) * entity.getAttributeValue(EntityAttributes.MOVEMENT_SPEED)));
        if(!entity.isOnGround() && !entity.isTouchingWater())
            entity.setForwardSpeed(Math.max(entity.forwardSpeed, DRIFT));
    }

    // The navigation sets the target again each tick
    private void aimAtRoomMiddle() {
        BlockPos cell = BlockPos.ofFloored(targetX, targetY, targetZ);
        VoxelShape shape = entity.getEntityWorld().getBlockState(cell).getCollisionShape(entity.getEntityWorld(), cell);
        if(!shape.isEmpty()) {
            targetX = roomMiddle(targetX, shape.getMin(Direction.Axis.X), shape.getMax(Direction.Axis.X));
            targetZ = roomMiddle(targetZ, shape.getMin(Direction.Axis.Z), shape.getMax(Direction.Axis.Z));
        }
    }

    // The middle of the room a block leaves in its cell when it lies against one side, not the middle of the cell: a body 0.6 wide fits beside a thin panel with 0.0125 to spare
    private static double roomMiddle(double target, double min, double max) {
        double cell = Math.floor(target);
        if(min > 0.5)
            return cell + min / 2;
        return max < 0.5 ? cell + (max + 1) / 2 : target;
    }

    // Also true for the hatch or hole above a ladder
    private boolean ontoLadder() {
        BlockPos target = BlockPos.ofFloored(targetX, targetY, targetZ);
        return entity.getEntityWorld().getBlockState(target).isIn(BlockTags.CLIMBABLE) || entity.getEntityWorld().getBlockState(target.down()).isIn(BlockTags.CLIMBABLE);
    }
}

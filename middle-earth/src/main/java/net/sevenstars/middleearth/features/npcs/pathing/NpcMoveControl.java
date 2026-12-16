package net.sevenstars.middleearth.features.npcs.pathing;

import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.shape.VoxelShape;

// Vanilla hops whenever the feet are in a block with a shape above them, which on a ladder is a climb up even when the way is down or aside; this one climbs by its own jump
public class NpcMoveControl extends MoveControl {
    // Slows down to step off a ledge onto a ladder, or it overshoots. Real speed is the square of this, a quarter
    private static final double SLOW = 0.5;
    // Off the ground a walk counts for a fiftieth, and vanilla stops any speed under 0.003 a tick: a slow walker would never drift off a ladder's top
    private static final float DRIFT = 0.2f;

    public NpcMoveControl(MobEntity entity) {
        super(entity);
    }

    @Override
    public void tick() {
        // Vanilla's jump only ends on landing, so one that hits a ladder never ends
        if(state == State.JUMPING && entity.isClimbing())
            state = State.WAIT;
        if(state == State.MOVE_TO) {
            aimAtRoomMiddle();
            jumpOntoRise();
            boolean climbing = entity.isClimbing();
            boolean dropping = targetY < entity.getY() - entity.getStepHeight();
            // On a ladder, or stepping down more than a step (a 9/16 bed is a step), the walk goes without the hop
            if(climbing || dropping) {
                walkWithoutHop(climbing, dropping);
                return;
            }
        }
        super.tick();
    }

    // Vanilla reads the target, and the navigation sets it again each tick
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

    // Vanilla measures the rise against the node's whole-number y, which a layer on a block hides
    private void jumpOntoRise() {
        if(entity.isOnGround() && !entity.isClimbing() && NpcPathNodeMaker.floorY(entity.getEntityWorld(), BlockPos.ofFloored(targetX, targetY, targetZ), entity.getStepHeight()) - entity.getY() > entity.getStepHeight()
                && Math.pow(targetX - entity.getX(), 2) + Math.pow(targetZ - entity.getZ(), 2) < Math.max(1, entity.getWidth()))
            entity.getJumpControl().setActive();
    }

    // Also true for the hatch or hole above a ladder
    private boolean ontoLadder() {
        BlockPos target = BlockPos.ofFloored(targetX, targetY, targetZ);
        return entity.getEntityWorld().getBlockState(target).isIn(BlockTags.CLIMBABLE) || entity.getEntityWorld().getBlockState(target.down()).isIn(BlockTags.CLIMBABLE);
    }

    // Vanilla's walk without its hop, and without its vertical term in the arrival test: a walker above its target is there when it is over it
    private void walkWithoutHop(boolean climbing, boolean dropping) {
        state = State.WAIT;
        // Up a ladder it climbs by jumping, and steers to the middle of the shaft meanwhile: off to one side its head catches on the floor beside the hole
        if(climbing && targetY > entity.getY())
            entity.getJumpControl().setActive();
        double dx = targetX - entity.getX();
        double dz = targetZ - entity.getZ();
        if(dx * dx + dz * dz < 2.5E-7) {
            entity.setForwardSpeed(0);
            return;
        }
        entity.setYaw(wrapDegrees(entity.getYaw(), (float) (MathHelper.atan2(dz, dx) * 180 / Math.PI) - 90, 90));
        entity.setMovementSpeed((float) (speed * (entity.isOnGround() && dropping && dx * dx + dz * dz < 1 && ontoLadder() ? SLOW : 1) * entity.getAttributeValue(EntityAttributes.MOVEMENT_SPEED)));
        if(!entity.isOnGround())
            entity.setForwardSpeed(Math.max(entity.forwardSpeed, DRIFT));
    }
}

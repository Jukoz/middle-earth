package net.sevenstars.middleearth.features.npcs.pathing;

import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

// Vanilla hops whenever the feet are in a block with a shape above them, wanted or not; this one hops only to rise more than a step and climbs by its own jump
public class NpcMoveControl extends MoveControl {
    // Blocks from its middle at which a strafe has to find a floor: past its own side, as it slides on a little
    private static final double LOOK_AHEAD = 0.6;
    // Slows down to step off a ledge onto a ladder, or it overshoots. Real speed is the square of this, a quarter
    private static final double SLOW = 0.5;
    // Off the ground a walk counts for a fiftieth, and vanilla stops any speed under 0.003 a tick: a slow walker would never drift off a ladder's top
    private static final float DRIFT = 0.2f;
    // Blocks a tick it still climbs over the top rung, as fast as on the ladder
    private static final double CLIMB = 0.12;

    public NpcMoveControl(MobEntity entity) {
        super(entity);
    }

    // Vanilla's walk, without its hop for a shape in the feet's cell: up a ladder on the way down, over a fire guard's leaf into the fire
    @Override
    public void tick() {
        if(state == State.STRAFE) {
            strafe();
            return;
        }
        // Vanilla leaves a strafe's sideways speed to die out, and the walk after it slides
        entity.setSidewaysSpeed(0);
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
        else if(dy > 0 && dy <= entity.getStepHeight() && isOverLadder())
            entity.setVelocity(entity.getVelocity().withAxis(Direction.Axis.Y, CLIMB));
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

    // Vanilla turns a strafe with no floor ahead into a step at the enemy, be it into lava or off a wall
    // Here it goes as asked, or along the edge, or away from it, and stands where none of them has a floor
    private void strafe() {
        state = State.WAIT;
        entity.setMovementSpeed((float) (speed * entity.getAttributeValue(EntityAttributes.MOVEMENT_SPEED)));
        for(float forward : new float[]{forwardMovement, 0, -forwardMovement})
            if(hasFloor(forward, sidewaysMovement)) {
                entity.setForwardSpeed(forward);
                entity.setSidewaysSpeed(sidewaysMovement);
                return;
            }
        entity.setForwardSpeed(0);
        entity.setSidewaysSpeed(0);
    }

    // Within a step up or down: on a path or a slab the feet are inside the floor's own cell, and the cell to stand in is the one above
    private boolean hasFloor(float forward, float sideways) {
        Vec3d ahead = new Vec3d(sideways, 0, forward).normalize().multiply(LOOK_AHEAD).rotateY(-entity.getYaw() * MathHelper.RADIANS_PER_DEGREE);
        Vec3d at = entity.getEntityPos().add(ahead);
        for(int y = MathHelper.ceil(at.y - entity.getStepHeight()); y <= MathHelper.floor(at.y + entity.getStepHeight()); y++) {
            PathNodeType type = entity.getNavigation().getNodeMaker().getDefaultNodeType(entity, BlockPos.ofFloored(at.x, y, at.z));
            if(type == PathNodeType.WALKABLE || type == PathNodeType.WATER_BORDER)
                return true;
        }
        return false;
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

    // Let go of the top rung it would rise a sixth of a block, too little for a floor raised by a shut trapdoor
    // A hatch shut over the ladder is a floor, and a hop off it needs its full height
    private boolean isOverLadder() {
        BlockPos feet = entity.getBlockPos();
        return !entity.isOnGround() && isLadder(feet.down())
                && !NpcPathNodeMaker.coversMiddle(entity.getEntityWorld().getBlockState(feet).getCollisionShape(entity.getEntityWorld(), feet), 0);
    }

    // Also true for the hatch or hole above a ladder
    private boolean ontoLadder() {
        BlockPos target = BlockPos.ofFloored(targetX, targetY, targetZ);
        return isLadder(target) || isLadder(target.down());
    }

    private boolean isLadder(BlockPos pos) {
        return NpcPathNodeMaker.isClimbable(entity.getEntityWorld(), pos);
    }
}

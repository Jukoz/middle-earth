package net.sevenstars.middleearth.entity.ai;

import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

// Vanilla's, but for a strafe that keeps to the floor, of an NPC or of the beast it rides
public class StrafeMoveControl extends MoveControl {
    // Blocks past its own side at which a strafe has to find a floor, as it slides on a little
    private static final double SLIDE = 0.3;

    public StrafeMoveControl(MobEntity entity) {
        super(entity);
    }

    @Override
    public void tick() {
        if(state == State.STRAFE)
            strafe();
        else
            super.tick();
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
        Vec3d ahead = new Vec3d(sideways, 0, forward).normalize().multiply(entity.getWidth() / 2 + SLIDE).rotateY(-entity.getYaw() * MathHelper.RADIANS_PER_DEGREE);
        Vec3d at = entity.getEntityPos().add(ahead);
        for(int y = MathHelper.ceil(at.y - entity.getStepHeight()); y <= MathHelper.floor(at.y + entity.getStepHeight()); y++) {
            PathNodeType type = entity.getNavigation().getNodeMaker().getDefaultNodeType(entity, BlockPos.ofFloored(at.x, y, at.z));
            if(type == PathNodeType.WALKABLE || type == PathNodeType.WATER_BORDER)
                return true;
        }
        return false;
    }
}

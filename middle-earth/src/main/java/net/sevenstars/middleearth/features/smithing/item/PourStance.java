package net.sevenstars.middleearth.features.smithing.item;

import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Where a crucible is poured from: the smith stands on one side of the target block facing straight in, eyes PITCH down.
 * The held crucible's lip is a fixed offset from the eyes (LIP_AHEAD ahead, LIP_RIGHT right, LIP_DOWN down), so the
 * spot is chosen to put the lip over the landing point and the stream falls straight onto it; a landing too deep in
 * the target for that leaves the smith clear of its face and the stream leaning in.
 */
public record PourStance(Vec3d spot, Vec3d lip, Vec3d land, float yaw, float pitch) {
    public static final double LIP_AHEAD = 0.85, LIP_RIGHT = 0.12, LIP_DOWN = 0.55, CLEAR = 0.35;
    public static final float PITCH = 30;

    public static PourStance of(BlockPos block, Vec3d land, Direction side, double eyeHeight) {
        double fx = -side.getOffsetX(), fz = -side.getOffsetZ(), rx = -fz, rz = fx;
        // from the landing point out past this side's face, far enough to stand clear of it
        double edge = side.getAxis().choose(block.getX(), 0, block.getZ()) + (side.getDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
        double ahead = Math.max(LIP_AHEAD, Math.abs(edge - side.getAxis().choose(land.x, 0, land.z)) + CLEAR);
        Vec3d spot = new Vec3d(land.x - fx * ahead - rx * LIP_RIGHT, block.getY(), land.z - fz * ahead - rz * LIP_RIGHT);
        Vec3d lip = spot.add(fx * LIP_AHEAD + rx * LIP_RIGHT, eyeHeight - LIP_DOWN, fz * LIP_AHEAD + rz * LIP_RIGHT);
        float yaw = (float) Math.toDegrees(Math.atan2(-fx, fz));
        return new PourStance(spot, lip, land, MathHelper.wrapDegrees(yaw), PITCH);
    }

    public static PourStance of(PlayerEntity player, BlockPos block, Vec3d land, Direction side) {
        return of(block, land, side, player.getDimensions(EntityPose.STANDING).eyeHeight());
    }

    /** The side to pour from: the nearest to the player whose spot is free and floored at the target's level; null if none. */
    public static @Nullable Direction side(World world, PlayerEntity player, BlockPos block, Vec3d land) {
        List<Direction> sides = new ArrayList<>(Direction.Type.HORIZONTAL.stream().toList());
        Vec3d away = player.getEntityPos().subtract(land);
        sides.sort(Comparator.comparingDouble(d -> -(away.x * d.getOffsetX() + away.z * d.getOffsetZ())));
        for (Direction side : sides) {
            Vec3d spot = of(player, block, land, side).spot();
            Box box = player.getDimensions(EntityPose.STANDING).getBoxAt(spot);
            BlockPos floor = BlockPos.ofFloored(spot.x, spot.y - 0.01, spot.z);
            if (world.isSpaceEmpty(player, box) && !world.getBlockState(floor).getCollisionShape(world, floor).isEmpty()) return side;
        }
        return null;
    }

    /** A point straight ahead of the stance's eyes, for looking along. */
    public Vec3d lookAt(double eyeHeight) {
        double yawR = yaw * MathHelper.RADIANS_PER_DEGREE, pitchR = pitch * MathHelper.RADIANS_PER_DEGREE;
        return spot.add(-Math.sin(yawR) * Math.cos(pitchR) * 2, eyeHeight - Math.sin(pitchR) * 2, Math.cos(yawR) * Math.cos(pitchR) * 2);
    }
}

package net.sevenstars.middleearth.features.cooking.showpiece;

import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A decor model bigger than one block: one core block carries the model, the rest of its footprint is invisible
 * {@link ShowpiecePartBlock}s. Parts and outline boxes are given facing north (in core-block pixels) and turned with it.
 */
public final class Showpiece {
    private final List<BlockPos> parts;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    /** @param parts block offsets from the core, facing north, core excluded; @param boxes outline in core pixels */
    public Showpiece(List<BlockPos> parts, List<Box> boxes) {
        this.parts = parts;
        for (Direction facing : Direction.Type.HORIZONTAL) {
            VoxelShape shape = VoxelShapes.empty();
            for (Box box : boxes) {
                double[] a = turn(box.minX - 8, box.minZ - 8, facing), b = turn(box.maxX - 8, box.maxZ - 8, facing);
                shape = VoxelShapes.union(shape, Block.createCuboidShape(Math.min(a[0], b[0]) + 8, box.minY, Math.min(a[1], b[1]) + 8,
                    Math.max(a[0], b[0]) + 8, box.maxY, Math.max(a[1], b[1]) + 8));
            }
            shapes.put(facing, shape.simplify());
        }
    }

    public int partCount() {
        return parts.size();
    }

    /** Part {@code index}'s offset from the core for a showpiece facing {@code facing}. */
    public BlockPos offset(int index, Direction facing) {
        BlockPos p = parts.get(index);
        double[] t = turn(p.getX(), p.getZ(), facing);
        return new BlockPos((int) Math.round(t[0]), p.getY(), (int) Math.round(t[1]));
    }

    /** The whole outline, in core-block coordinates. */
    public VoxelShape shape(Direction facing) {
        return shapes.get(facing);
    }

    /** The slice of the outline inside the block at {@code offset} from the core, in that block's coordinates. */
    public VoxelShape slice(Direction facing, BlockPos offset) {
        VoxelShape moved = shape(facing).offset(-offset.getX(), -offset.getY(), -offset.getZ());
        return VoxelShapes.combineAndSimplify(moved, VoxelShapes.fullCube(), net.minecraft.util.function.BooleanBiFunction.AND);
    }

    // same turn as the blockstate's y rotation: north -> east -> south -> west, clockwise seen from above
    private static double[] turn(double x, double z, Direction facing) {
        return switch (facing) {
            case EAST -> new double[]{-z, x};
            case SOUTH -> new double[]{-x, -z};
            case WEST -> new double[]{z, -x};
            default -> new double[]{x, z};
        };
    }
}

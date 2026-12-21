package net.sevenstars.middleearth.block.special.optics;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.WallMountedBlock;
import net.minecraft.block.enums.BlockFace;
import net.minecraft.state.StateManager;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Crystal Mirror from the assets repo: a crystal pane on a turned stand over a flat disc base, mounted on a floor,
 * wall or ceiling like a button, its face toward whoever set it down. No behaviour yet.
 */
public class CrystalMirrorBlock extends WallMountedBlock {
    private final net.sevenstars.middleearth.perf.ShapeMemo middleearth$collisionShapeMemo = new net.sevenstars.middleearth.perf.ShapeMemo();

    public static final MapCodec<CrystalMirrorBlock> CODEC = createCodec(CrystalMirrorBlock::new);
    // the floor model facing north, crystal toward +Z, as in the model file
    private static final List<Box> PARTS = List.of(new Box(2, 0, 2, 14, 0.5, 14), new Box(6, 0, 6, 10, 6, 10),
            new Box(1, 6, 7, 15, 8, 9), new Box(-3, 6, 7.5, 19, 20, 8.5), new Box(1, 10, 6, 15, 24, 10), new Box(2, 11, 10, 14, 23, 12));
    // what it stands in: its own column, as tall as the frame
    private static final Box COLUMN = new Box(0, 0, 0, 16, 24, 16);
    private static final Map<BlockState, VoxelShape> OUTLINES = new HashMap<>();
    private static final Map<BlockState, VoxelShape> COLUMNS = new HashMap<>();

    public CrystalMirrorBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACE, BlockFace.FLOOR).with(FACING, Direction.NORTH));
        for (BlockState state : getStateManager().getStates()) {
            OUTLINES.put(state, PARTS.stream().map(b -> shape(b, state)).reduce(VoxelShapes.empty(), VoxelShapes::union));
            COLUMNS.put(state, shape(COLUMN, state));
        }
    }

    @Override
    protected MapCodec<? extends WallMountedBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACE, FACING);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return OUTLINES.get(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = middleearth$collisionShapeMemo.get(state);
        return shape != null ? shape : middleearth$collisionShapeMemo.put(state, middleearth$computeCollisionShape(state));
    }

    private VoxelShape middleearth$computeCollisionShape(BlockState state) {
        return VoxelShapes.combineAndSimplify(OUTLINES.get(state), COLUMNS.get(state), BooleanBiFunction.AND);
    }

    // turns a floor-model box the same way the blockstate turns the model: x first, then y
    private static VoxelShape shape(Box box, BlockState state) {
        int x = switch (state.get(FACE)) { case FLOOR -> 0; case WALL -> 90; case CEILING -> 180; };
        int y = switch (state.get(FACE)) {
            case CEILING -> switch (state.get(FACING)) { case EAST -> 270; case SOUTH -> 0; case WEST -> 90; default -> 180; };
            default -> switch (state.get(FACING)) { case EAST -> 90; case SOUTH -> 180; case WEST -> 270; default -> 0; };
        };
        double[] a = turn(box.minX, box.minY, box.minZ, x, y), b = turn(box.maxX, box.maxY, box.maxZ, x, y);
        return Block.createCuboidShape(Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.min(a[2], b[2]),
                Math.max(a[0], b[0]), Math.max(a[1], b[1]), Math.max(a[2], b[2]));
    }

    private static double[] turn(double px, double py, double pz, int x, int y) {
        for (int i = 0; i < x / 90; i++) {
            double ny = pz, nz = 16 - py;
            py = ny;
            pz = nz;
        }
        for (int i = 0; i < y / 90; i++) {
            double nx = 16 - pz, nz = px;
            px = nx;
            pz = nz;
        }
        return new double[]{px, py, pz};
    }
}

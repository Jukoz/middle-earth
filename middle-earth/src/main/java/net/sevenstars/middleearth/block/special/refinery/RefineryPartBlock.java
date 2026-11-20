package net.sevenstars.middleearth.block.special.refinery;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

/**
 * One cell of a formed refinery. It draws its slice of the theme's model and takes its shape from the model's cubes;
 * the block that stood here is kept by the Hearth. Using a cell works the lever, bellows or mould under the cursor (by hand only, never by
 * stepping on it);
 * breaking one brings the refinery apart and drops what this cell was built from.
 */
public class RefineryPartBlock extends Block {
    public static final MapCodec<RefineryPartBlock> CODEC = createCodec(RefineryPartBlock::new);
    public static final IntProperty CELL = IntProperty.of("cell", 0, RefineryShapes.CELLS - 1);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final EnumProperty<RefineryTheme> THEME = EnumProperty.of("theme", RefineryTheme.class);

    /** The pot and the walls and roof round it collide as whole blocks, so nobody climbs into the crucible. */
    private static final boolean[] SEALED = new boolean[RefineryShapes.CELLS];

    static {
        for (int i = 0; i < SEALED.length; i++) {
            RefineryLayout.Kind kind = RefineryLayout.PARTS.get(i).kind();
            SEALED[i] = kind == RefineryLayout.Kind.GRAY_POT || kind == RefineryLayout.Kind.HORSESHOE
                || kind == RefineryLayout.Kind.TOP_SLAB || kind == RefineryLayout.Kind.SIDE_SLAB;
        }
    }

    private static final VoxelShape[][][] SOLID = new VoxelShape[RefineryTheme.values().length][RefineryShapes.CELLS][4];
    private static final VoxelShape[][][] OUTLINE = new VoxelShape[RefineryTheme.values().length][RefineryShapes.CELLS][4];

    public RefineryPartBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(CELL, 1).with(FACING, Direction.SOUTH)
            .with(THEME, RefineryTheme.BLACK_SPEECH));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(CELL, FACING, THEME);
    }

    /** Candle-level light: the firebox cell for its flames and the pot cell for the molten metal the pour runs from. */
    public static int luminance(BlockState state) {
        RefineryLayout.Kind kind = RefineryLayout.PARTS.get(state.get(CELL)).kind();
        return kind == RefineryLayout.Kind.BARS || kind == RefineryLayout.Kind.GRAY_POT ? 3 : 0;
    }

    public static BlockState of(RefineryTheme theme, int cell, Direction front, Block part) {
        return part.getDefaultState().with(CELL, cell).with(FACING, front).with(THEME, theme);
    }

    /** The cell's solid cubes turned to the build's facing; cached per theme, cell and facing. */
    public static VoxelShape solid(RefineryTheme theme, int cell, Direction front) {
        VoxelShape[] byFacing = SOLID[theme.ordinal()][cell];
        int f = front.getHorizontalQuarterTurns();
        if (byFacing[f] == null) {
            byFacing[f] = boxes(RefineryShapes.BOXES[theme.ordinal()][cell], front);
        }
        return byFacing[f];
    }

    /** The solid cubes plus the ones only meant for aiming at (the pour lever's handle). */
    public static VoxelShape outline(RefineryTheme theme, int cell, Direction front) {
        VoxelShape[] byFacing = OUTLINE[theme.ordinal()][cell];
        int f = front.getHorizontalQuarterTurns();
        if (byFacing[f] == null) {
            byFacing[f] = VoxelShapes.union(solid(theme, cell, front),
                boxes(RefineryShapes.OUTLINE_ONLY[theme.ordinal()][cell], front)).simplify();
        }
        return byFacing[f];
    }

    private static VoxelShape boxes(float[][] boxes, Direction front) {
        Direction right = RefineryLayout.right(front);
        VoxelShape shape = VoxelShapes.empty();
        for (float[] b : boxes) {
            double x1 = turnX(b[0], b[2], right, front), z1 = turnZ(b[0], b[2], right, front);
            double x2 = turnX(b[3], b[5], right, front), z2 = turnZ(b[3], b[5], right, front);
            shape = VoxelShapes.union(shape, VoxelShapes.cuboid(Math.min(x1, x2) / 16, b[1] / 16, Math.min(z1, z2) / 16,
                Math.max(x1, x2) / 16, b[4] / 16, Math.max(z1, z2) / 16));
        }
        return shape.simplify();
    }

    private static double turnX(double x, double z, Direction right, Direction front) {
        return 8 + (x - 8) * right.getOffsetX() + (z - 8) * front.getOffsetX();
    }

    private static double turnZ(double x, double z, Direction right, Direction front) {
        return 8 + (x - 8) * right.getOffsetZ() + (z - 8) * front.getOffsetZ();
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return outline(state.get(THEME), state.get(CELL), state.get(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SEALED[state.get(CELL)] ? VoxelShapes.fullCube() : solid(state.get(THEME), state.get(CELL), state.get(FACING));
    }

    // sealed cells collide as full cubes, which would otherwise make the game shade them like solid stone
    @Override
    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected VoxelShape getCullingShape(BlockState state) {
        return VoxelShapes.empty();
    }

    public static BlockPos hearth(BlockState state, BlockPos pos) {
        return RefineryLayout.hearthOf(pos, state.get(FACING), state.get(CELL));
    }

    private static @Nullable RefineryHearthBlockEntity hearth(World world, BlockState state, BlockPos pos) {
        return world.getBlockEntity(hearth(state, pos)) instanceof RefineryHearthBlockEntity hearth ? hearth : null;
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player,
                                         Hand hand, BlockHitResult hit) {
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        RefineryHearthBlockEntity hearth = hearth(world, state, pos);
        if (hearth == null) {
            return ActionResult.PASS;
        }
        RefineryHearthBlockEntity.Control control = hearth.controlAt(hit.getPos());
        if (control == null) {
            return ActionResult.PASS;
        }
        if (!world.isClient() && player instanceof ServerPlayerEntity serverPlayer) {
            hearth.use(control, serverPlayer);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient()) {
            RefineryHearthBlockEntity hearth = hearth(world, state, pos);
            if (hearth != null) {
                hearth.partBroken(pos, player);
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        RefineryHearthBlockEntity hearth = hearth(world, state, pos);
        if (hearth != null) {
            hearth.partRemoved(pos);
        }
        super.onStateReplaced(state, world, pos, moved);
    }

    @Override
    protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        return ItemStack.EMPTY;
    }
}

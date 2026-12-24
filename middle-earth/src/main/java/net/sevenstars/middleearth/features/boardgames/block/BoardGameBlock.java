package net.sevenstars.middleearth.features.boardgames.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.features.boardgames.BoardGames;
import org.jetbrains.annotations.Nullable;

/**
 * A game board laid over two or four blocks. Placing it lays out every part from the near-left corner, which holds the
 * game; breaking any part breaks the whole board. FACING points from the board back towards the player who placed
 * it, whose side is seat 0. PART = column + 2 × row, counted rightwards and away from that player.
 */
public class BoardGameBlock extends BlockWithEntity {
    public static final EnumProperty<Direction> FACING = HorizontalFacingBlock.FACING;
    public static final IntProperty PART = IntProperty.of("part", 0, 3);

    private final BoardKind kind;
    private final MapCodec<BoardGameBlock> codec;
    private final VoxelShape shape;

    public BoardGameBlock(Settings settings, BoardKind kind) {
        super(settings);
        this.kind = kind;
        this.codec = createCodec(s -> new BoardGameBlock(s, kind));
        this.shape = Block.createCuboidShape(0, 0, 0, 16, Math.max(1, kind.height), 16);
        setDefaultState(getDefaultState().with(FACING, Direction.SOUTH).with(PART, 0));
    }

    public BoardKind kind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return codec;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    /** Rightwards along the board, seen from seat 0. */
    public static Direction right(Direction facing) {
        return facing.rotateYCounterclockwise();
    }

    /** Away from seat 0, across the board. */
    public static Direction far(Direction facing) {
        return facing.getOpposite();
    }

    public static BlockPos partPos(BlockPos origin, Direction facing, int part) {
        return origin.offset(right(facing), part % 2).offset(far(facing), part / 2);
    }

    /** The near-left part, which holds the block entity. */
    public static BlockPos originPos(BlockState state, BlockPos pos) {
        Direction facing = state.get(FACING);
        int part = state.get(PART);
        return pos.offset(right(facing), -(part % 2)).offset(far(facing), -(part / 2));
    }

    /** Converts a world point into board pixels {u, v} for the board whose origin part is at {@code origin}. */
    public static double[] boardPoint(BlockPos origin, Direction facing, Vec3d point) {
        Vec3d d = point.subtract(origin.toCenterPos());
        Direction r = right(facing), f = far(facing);
        double u = d.x * r.getOffsetX() + d.z * r.getOffsetZ() + 0.5;
        double v = d.x * f.getOffsetX() + d.z * f.getOffsetZ() + 0.5;
        return new double[]{u * 16, v * 16};
    }

    private boolean validPart(int part) {
        return part % 2 < kind.width && part / 2 < kind.depth;
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();
        World world = ctx.getWorld();
        for (int part = 0; part < 4; part++) {
            if (!validPart(part)) continue;
            BlockPos p = partPos(ctx.getBlockPos(), facing, part);
            if (part > 0 && (!world.getBlockState(p).canReplace(ctx) || !world.getWorldBorder().contains(p))) return null;
            if (kind == BoardKind.MERELS && !supported(world, p)) return null;
        }
        return getDefaultState().with(FACING, facing).with(PART, 0);
    }

    private static boolean supported(WorldView world, BlockPos pos) {
        return !world.getBlockState(pos.down()).isAir();
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (world.isClient()) return;
        Direction facing = state.get(FACING);
        for (int part = 1; part < 4; part++) {
            if (validPart(part)) world.setBlockState(partPos(pos, facing, part), state.with(PART, part), Block.NOTIFY_ALL);
        }
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
                                                   Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        Direction facing = state.get(FACING);
        BlockPos origin = originPos(state, pos);
        for (int part = 0; part < 4; part++) {
            if (!validPart(part) || !partPos(origin, facing, part).equals(neighborPos)) continue;
            if (!(neighborState.isOf(this) && neighborState.get(PART) == part && neighborState.get(FACING) == facing)) {
                return Blocks.AIR.getDefaultState();
            }
        }
        if (direction == Direction.DOWN && kind == BoardKind.MERELS && !supported(world, pos)) {
            return Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return kind != BoardKind.MERELS || supported(world, pos);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shape;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return kind == BoardKind.MERELS ? VoxelShapes.empty() : shape;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && world.getBlockEntity(originPos(state, pos)) instanceof BoardGameBlockEntity board) {
            board.use(player, hit.getPos());
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(PART) == 0 ? new BoardGameBlockEntity(pos, state) : null;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient() || state.get(PART) != 0 ? null : validateTicker(type, BoardGames.BOARD_ENTITY, BoardGameBlockEntity::serverTick);
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}

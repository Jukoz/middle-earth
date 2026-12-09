package net.sevenstars.middleearth.features.smithing.block.castingbench;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BlockStateComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleMould;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A half-slab Casting Bench of any {@link BenchStone}, a ceramic mould bed inlaid in its top. Benches side by side join
 * into a pair (twice the pour) and four in a square into a 2x2 (four times); a third beside a pair waits for the
 * square. A group shares one mould and is poured into from Locking Crucible Tongs (CastingBenchClicks). The stone,
 * mould and place in the group are block state, drawn by one multipart blockstate; the cast is the block entity's.
 */
public class CastingBenchBlock extends BlockWithEntity {
    public static final EnumProperty<BenchStone> STONE = EnumProperty.of("stone", BenchStone.class);
    public static final EnumProperty<CrucibleMould> MOULD = EnumProperty.of("mould", CrucibleMould.class);
    public static final EnumProperty<BenchShape> SHAPE = EnumProperty.of("shape", BenchShape.class);
    public static final int TOP = 11;
    private static final VoxelShape OUTLINE = Block.createCuboidShape(0, 0, 0, 16, TOP, 16);

    public CastingBenchBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(STONE, BenchStone.COBBLED_ANDESITE)
            .with(MOULD, CrucibleMould.INGOT).with(SHAPE, BenchShape.SINGLE));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(CastingBenchBlock::new);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(STONE, MOULD, SHAPE);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return OUTLINE;
    }

    public static ItemStack item(BenchStone stone) {
        ItemStack stack = new ItemStack(SmithingItems.CASTING_BENCH);
        stack.set(DataComponentTypes.BLOCK_STATE, BlockStateComponent.DEFAULT.with(STONE, stone));
        return stack;
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState state = getDefaultState();
        BlockStateComponent stone = ctx.getStack().get(DataComponentTypes.BLOCK_STATE);
        if (stone != null) state = stone.applyToState(state).with(MOULD, CrucibleMould.INGOT).with(SHAPE, BenchShape.SINGLE);
        return state;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (world instanceof ServerWorld server) relink(server, pos, pos);
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        super.onStateReplaced(state, world, pos, moved);
        if (!world.getBlockState(pos).isOf(this)) relink(world, pos, null);
    }

    @Override
    protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        return item(state.get(STONE));
    }

    // --- grouping ---

    public static boolean isBench(WorldView world, BlockPos pos) {
        return world.getBlockState(pos).getBlock() instanceof CastingBenchBlock;
    }

    /** The benches of the group at {@code pos} (it first) as they stand now. */
    public static List<BlockPos> group(WorldView world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof CastingBenchBlock)) return List.of();
        return state.get(SHAPE).members(pos);
    }

    // a group stands while every member is a bench that names this group too
    private static boolean whole(WorldView world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof CastingBenchBlock)) return false;
        BenchShape shape = state.get(SHAPE);
        for (BlockPos member : shape.members(pos)) {
            BlockState there = world.getBlockState(member);
            if (!(there.getBlock() instanceof CastingBenchBlock) || there.get(SHAPE) != shape.at(pos, member)) return false;
        }
        return true;
    }

    private static boolean holdsCast(World world, BlockPos pos) {
        return world.getBlockEntity(pos) instanceof CastingBenchBlockEntity bench && bench.hasCast();
    }

    /**
     * Regroups the benches round a change at {@code changed}: groups broken by it come apart, then squares form where
     * four free benches of one stone stand, then pairs of one stone, the newly placed bench ({@code placed}, if any)
     * joining last so an existing group keeps its mould. A bench holding a cast keeps its group until that group comes apart.
     */
    public static void relink(ServerWorld world, BlockPos changed, @Nullable BlockPos placed) {
        List<BlockPos> near = new ArrayList<>();
        for (BlockPos at : BlockPos.iterate(changed.add(-2, 0, -2), changed.add(2, 0, 2))) {
            if (isBench(world, at)) near.add(at.toImmutable());
        }
        Set<BlockPos> free = new HashSet<>();
        for (BlockPos at : near) {
            if (!whole(world, at)) setShape(world, at, BenchShape.SINGLE, null);
        }
        for (BlockPos at : near) {
            if (world.getBlockState(at).get(SHAPE) == BenchShape.SINGLE && !holdsCast(world, at)) free.add(at);
        }
        // a pair beside two free benches becomes a square too
        for (BlockPos at : near) {
            BenchShape shape = world.getBlockState(at).get(SHAPE);
            if (shape != BenchShape.SINGLE && !shape.square() && shape.members(at).stream().noneMatch(m -> holdsCast(world, m))) {
                for (BlockPos m : shape.members(at)) free.add(m);
            }
        }
        for (BlockPos at : near) {
            for (BlockPos nw : new BlockPos[]{at, at.west(), at.north(), at.north().west()}) {
                List<BlockPos> square = List.of(nw, nw.east(), nw.south(), nw.south().east());
                if (!free.containsAll(square) || !sameStone(world, square) || !square.stream().allMatch(m -> pairedWithin(world, m, square))) continue;
                CrucibleMould mould = mouldOf(world, square, placed);
                for (BlockPos m : square) {
                    setShape(world, m, BenchShape.corner(nw, m), mould);
                    free.remove(m);
                }
            }
        }
        // what is left free and not already in a whole pair pairs up
        for (BlockPos at : near) {
            if (!free.contains(at) || world.getBlockState(at).get(SHAPE) != BenchShape.SINGLE) continue;
            for (Direction side : new Direction[]{Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH}) {
                BlockPos other = at.offset(side);
                if (!free.contains(other) || world.getBlockState(other).get(SHAPE) != BenchShape.SINGLE || !sameStone(world, List.of(at, other))) continue;
                CrucibleMould mould = mouldOf(world, List.of(at, other), placed);
                setShape(world, at, BenchShape.pairOf(side), mould);
                setShape(world, other, BenchShape.pairOf(side.getOpposite()), mould);
                free.remove(at);
                free.remove(other);
                break;
            }
        }
    }

    // only benches of one stone join
    private static boolean sameStone(World world, List<BlockPos> members) {
        BenchStone stone = world.getBlockState(members.getFirst()).get(STONE);
        return members.stream().allMatch(m -> world.getBlockState(m).get(STONE) == stone);
    }

    // a corner of a would-be square may already pair only with another corner of it
    private static boolean pairedWithin(World world, BlockPos at, List<BlockPos> square) {
        BenchShape shape = world.getBlockState(at).get(SHAPE);
        return shape == BenchShape.SINGLE || square.containsAll(shape.members(at));
    }

    // the mould of a member that was there before, else the placed bench's
    private static CrucibleMould mouldOf(World world, List<BlockPos> members, @Nullable BlockPos placed) {
        for (BlockPos m : members) {
            if (!m.equals(placed)) return world.getBlockState(m).get(MOULD);
        }
        return world.getBlockState(members.getFirst()).get(MOULD);
    }

    private static void setShape(World world, BlockPos pos, BenchShape shape, @Nullable CrucibleMould mould) {
        BlockState state = world.getBlockState(pos);
        BlockState next = state.with(SHAPE, shape);
        if (mould != null) next = next.with(MOULD, mould);
        if (next != state) world.setBlockState(pos, next, Block.NOTIFY_ALL);
    }

    /** Sets every bench of the group to the mould, when none holds a cast; false if one does. */
    public static boolean setMould(World world, BlockPos pos, CrucibleMould mould) {
        List<BlockPos> members = group(world, pos);
        if (members.isEmpty() || members.stream().anyMatch(m -> holdsCast(world, m))) return false;
        for (BlockPos m : members) {
            BlockState state = world.getBlockState(m);
            if (state.getBlock() instanceof CastingBenchBlock && state.get(MOULD) != mould) world.setBlockState(m, state.with(MOULD, mould), Block.NOTIFY_ALL);
        }
        return true;
    }

    // --- the block entity: the cast and its cooling ---

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CastingBenchBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (!(world instanceof ServerWorld server)) return null;
        return validateTicker(type, SmithingBlockEntities.CASTING_BENCH, (w, pos, s, bench) -> bench.tick(server));
    }
}

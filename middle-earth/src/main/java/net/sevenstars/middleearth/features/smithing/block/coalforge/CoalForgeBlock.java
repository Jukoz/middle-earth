package net.sevenstars.middleearth.features.smithing.block.coalforge;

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
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCollisionHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsBlock;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * A one-block coal forge of any {@link ForgeStone}: walls round a bed of coals that pieces are set down in or held in
 * with tongs (ForgeClicks, ForgeHold). Everything that shows is block state, drawn by one multipart blockstate: the
 * stone, the fire (empty, coal, lit), the side another forge of the same stone is joined on (two side by side make one
 * long forge) and the side of the first bellows set against it blowing in, which shows a tuyere and is the only one
 * that helps. Its fuelbox lights itself while there is work (CoalForgeBlockEntity).
 */
public class CoalForgeBlock extends BlockWithEntity {
    public static final EnumProperty<ForgeStone> STONE = EnumProperty.of("stone", ForgeStone.class);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final EnumProperty<Side> JOINED = EnumProperty.of("joined", Side.class);
    public static final EnumProperty<Side> BELLOWS = EnumProperty.of("bellows", Side.class);
    public static final EnumProperty<Fire> FIRE = EnumProperty.of("fire", Fire.class);
    /** Heights in pixels: the bed of coals, its top, and the walls. */
    public static final int BED = 7, WALL = 2, TOP = 10;
    // by JOINED: the joined side has no wall between its corner posts
    private static final Map<Side, VoxelShape> SHAPES = new EnumMap<>(Side.class);

    static {
        VoxelShape corners = VoxelShapes.union(Block.createCuboidShape(0, 0, 0, 16, BED, 16),
            Block.createCuboidShape(0, BED, 0, WALL, TOP, WALL), Block.createCuboidShape(16 - WALL, BED, 0, 16, TOP, WALL),
            Block.createCuboidShape(0, BED, 16 - WALL, WALL, TOP, 16), Block.createCuboidShape(16 - WALL, BED, 16 - WALL, 16, TOP, 16));
        Map<Direction, VoxelShape> walls = Map.of(
            Direction.NORTH, Block.createCuboidShape(WALL, BED, 0, 16 - WALL, TOP, WALL),
            Direction.SOUTH, Block.createCuboidShape(WALL, BED, 16 - WALL, 16 - WALL, TOP, 16),
            Direction.WEST, Block.createCuboidShape(0, BED, WALL, WALL, TOP, 16 - WALL),
            Direction.EAST, Block.createCuboidShape(16 - WALL, BED, WALL, 16, TOP, 16 - WALL));
        for (Side joined : Side.values()) {
            VoxelShape shape = corners;
            for (Map.Entry<Direction, VoxelShape> wall : walls.entrySet())
                if (wall.getKey() != joined.side) shape = VoxelShapes.union(shape, wall.getValue());
            SHAPES.put(joined, shape);
        }
    }

    public enum Fire implements StringIdentifiable {
        EMPTY, COAL, LIT;

        @Override
        public String asString() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public enum Side implements StringIdentifiable {
        NONE(null), NORTH(Direction.NORTH), EAST(Direction.EAST), SOUTH(Direction.SOUTH), WEST(Direction.WEST);

        public final @Nullable Direction side;

        Side(@Nullable Direction side) {
            this.side = side;
        }

        public static Side of(@Nullable Direction side) {
            return side == null ? NONE : valueOf(side.name());
        }

        @Override
        public String asString() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public CoalForgeBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(STONE, ForgeStone.COBBLED_ANDESITE).with(FACING, Direction.NORTH)
            .with(JOINED, Side.NONE).with(BELLOWS, Side.NONE).with(FIRE, Fire.EMPTY));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(CoalForgeBlock::new);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(STONE, FACING, JOINED, BELLOWS, FIRE);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES.get(state.get(JOINED));
    }

    /** A point (block units, from the block's corner) on or over the coals rather than the walls. */
    public static boolean inCoals(BlockState state, double x, double y, double z) {
        double in = WALL / 16.0 - 1.0E-3, out = 1 - in;
        Direction joined = state.get(JOINED).side;
        // the joined side's coals run on to the edge between the corner posts
        double x0 = joined == Direction.WEST ? -1 : in, x1 = joined == Direction.EAST ? 2 : out;
        double z0 = joined == Direction.NORTH ? -1 : in, z1 = joined == Direction.SOUTH ? 2 : out;
        boolean posts = (x < in || x > out) && (z < in || z > out);
        return !posts && x > x0 && x < x1 && z > z0 && z < z1 && y > BED / 16.0 - 0.05;
    }

    public static @Nullable BlockPos partner(BlockPos pos, BlockState state) {
        Direction side = state.get(JOINED).side;
        return side == null ? null : pos.offset(side);
    }

    public static ItemStack item(ForgeStone stone) {
        ItemStack stack = new ItemStack(SmithingItems.COAL_FORGE);
        stack.set(DataComponentTypes.BLOCK_STATE, BlockStateComponent.DEFAULT.with(STONE, stone));
        return stack;
    }

    // --- placing: the stone comes from the item; a lone forge of the same stone beside it joins, whichever way either faces ---

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState state = getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing());
        BlockStateComponent stone = ctx.getStack().get(DataComponentTypes.BLOCK_STATE);
        if (stone != null) state = stone.applyToState(state).with(JOINED, Side.NONE).with(BELLOWS, Side.NONE).with(FIRE, Fire.EMPTY);
        Direction facing = state.get(FACING);
        // the placer's left and right first, then ahead and behind
        for (Direction side : new Direction[]{facing.rotateYCounterclockwise(), facing.rotateYClockwise(), facing, facing.getOpposite()}) {
            BlockState there = ctx.getWorld().getBlockState(ctx.getBlockPos().offset(side));
            if (there.isOf(this) && there.get(STONE) == state.get(STONE) && there.get(JOINED) == Side.NONE
                && there.get(BELLOWS).side != side.getOpposite()) {
                state = state.with(JOINED, Side.of(side));
                break;
            }
        }
        return withBellows(ctx.getWorld(), ctx.getBlockPos(), state);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        BlockPos other = partner(pos, state);
        if (!world.isClient() && other != null) {
            Direction back = state.get(JOINED).side.getOpposite();
            world.setBlockState(other, world.getBlockState(other).with(JOINED, Side.of(back)), Block.NOTIFY_ALL);
        }
    }

    /** A bellows beside it at {@code side}, blowing into it. */
    private static boolean blowsIn(WorldView world, BlockPos pos, Direction side) {
        BlockState there = world.getBlockState(pos.offset(side));
        return there.getBlock() instanceof BellowsBlock && there.get(BellowsBlock.FACING) == side.getOpposite();
    }

    /** Keeps the bellows side while its bellows stays; when there is none, takes the first one found blowing in. */
    private static BlockState withBellows(WorldView world, BlockPos pos, BlockState state) {
        Direction current = state.get(BELLOWS).side;
        if (current != null && current != state.get(JOINED).side && blowsIn(world, pos, current)) return state;
        for (Direction side : Direction.Type.HORIZONTAL) {
            if (side != state.get(JOINED).side && blowsIn(world, pos, side)) return state.with(BELLOWS, Side.of(side));
        }
        return state.with(BELLOWS, Side.NONE);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos, Direction direction,
                                                   BlockPos neighborPos, BlockState neighborState, Random random) {
        if (state.get(JOINED).side == direction
            && !(neighborState.isOf(this) && neighborState.get(JOINED).side == direction.getOpposite())) {
            state = state.with(JOINED, Side.NONE);
        }
        return direction.getAxis().isHorizontal() ? withBellows(world, pos, state) : state;
    }

    @Override
    protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        return item(state.get(STONE));
    }

    // --- the block entity: fuelbox, pieces, the last bellows pump ---

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CoalForgeBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (!(world instanceof ServerWorld server)) return null;
        return validateTicker(type, SmithingBlockEntities.COAL_FORGE, (w, pos, s, forge) -> forge.tick(server, s));
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(FIRE) != Fire.LIT) return;
        if (random.nextInt(3) == 0) {
            world.addParticleClient(ParticleTypes.SMOKE, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.6,
                pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.02, 0);
        }
        if (random.nextInt(10) == 0) {
            world.playSoundClient(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BLOCK_CAMPFIRE_CRACKLE,
                SoundCategory.BLOCKS, 0.6F, 1.0F, false);
        }
    }

    /** Lit coals burn whatever stands in them, sneaking or not, as a campfire does, and set it alight. */
    @Override
    protected void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, EntityCollisionHandler handler, boolean bl) {
        if (world instanceof ServerWorld server && state.get(FIRE) == Fire.LIT && entity instanceof LivingEntity
            && inCoals(state, entity.getX() - pos.getX(), entity.getY() - pos.getY(), entity.getZ() - pos.getZ())) {
            entity.serverDamage(server.getDamageSources().campfire(), 1);
            if (!entity.isFireImmune()) entity.setOnFireFor(4);
        }
        super.onEntityCollision(state, world, pos, entity, handler, bl);
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        Direction joined = state.get(JOINED).side, bellows = state.get(BELLOWS).side;
        state = state.with(FACING, rotation.rotate(state.get(FACING)));
        if (joined != null) state = state.with(JOINED, Side.of(rotation.rotate(joined)));
        return bellows == null ? state : state.with(BELLOWS, Side.of(rotation.rotate(bellows)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return rotate(state, mirror.getRotation(state.get(FACING)));
    }
}

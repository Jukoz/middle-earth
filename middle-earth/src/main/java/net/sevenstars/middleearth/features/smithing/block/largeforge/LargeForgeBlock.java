package net.sevenstars.middleearth.features.smithing.block.largeforge;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.sevenstars.middleearth.client.particle.ParticleBudget;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeStation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Large Forge from the assets repo: 3 wide, 3 tall, 2 deep, one block id in 18 cells.
 * Cell 8 (middle column, middle height, front row) draws the model, which spans the rest; the others draw nothing but
 * share its outline, collide with their part of it, and take the whole forge down with them. The anchor keeps the
 * forge (LargeForgeBlockEntity); clicks on any cell reach it through ForgeStation.at, and its fire lights every cell.
 * Lit, it flames and smokes as the racial forges do: in the fuelbox arch, over the coal bed and out of the chimney.
 */
public class LargeForgeBlock extends HorizontalFacingBlock implements net.minecraft.block.BlockEntityProvider {
    public static final MapCodec<LargeForgeBlock> CODEC = createCodec(LargeForgeBlock::new);
    /** The cell, x * 6 + y * 2 + z with x, y 0..2 across and up and z 0..1 front to back. */
    public static final IntProperty CELL = IntProperty.of("cell", 0, 17);
    public static final BooleanProperty LIT = Properties.LIT;
    public static final int ANCHOR = 8;
    // the model's boxes in px, anchor-relative, front to the north
    private static final double[][] BOXES = {
        {0, -16, 0, 16, 0, 16}, {16, -16, 0, 26, 0, 16}, {-10, -16, 0, 0, 0, 16}, {0, -16, 16, 16, 0, 32},
        {16, -16, 16, 26, 0, 32}, {-10, -16, 16, 0, 0, 32}, {16, 0, 16, 26, 16, 32}, {16, 0, 8, 26, 16, 16},
        {-10, 0, 16, 0, 16, 32}, {-10, 0, 8, 0, 16, 16}, {0, 16, 16, 16, 32, 32}, {0, 9, 8, 16, 16, 16},
        {-5, 0, 6, 0, 14, 8}, {16, 0, 6, 21, 14, 8}, {0, 9, 6, 16, 14, 8}, {0, 0, 16, 16, 16, 32},
        {-16, -16, 18, -10, -7, 30}, {26, -16, 18, 32, -7, 30}};
    private static final Map<Direction, VoxelShape> WHOLE = VoxelShapes.createHorizontalFacingShapeMap(whole());
    private static final Map<BlockState, VoxelShape> OUTLINE = new ConcurrentHashMap<>(), COLLISION = new ConcurrentHashMap<>();
    // set while the forge takes its own cells away, so their removal doesn't start another
    private static boolean clearing;

    public LargeForgeBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(CELL, ANCHOR).with(LIT, false));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<net.minecraft.block.Block, BlockState> builder) {
        builder.add(FACING, CELL, LIT);
    }

    private static VoxelShape whole() {
        VoxelShape out = VoxelShapes.empty();
        for (double[] b : BOXES) out = VoxelShapes.union(out, Block.createCuboidShape(b[0], b[1], b[2], b[3], b[4], b[5]));
        return out;
    }

    /** Where cell {@code cell} lies from the anchor, for a forge whose front faces {@code facing}. */
    public static BlockPos offset(Direction facing, int cell) {
        int x = cell / 6 - 1, y = cell / 2 % 3 - 1, z = cell % 2;
        Direction right = facing.rotateYClockwise(), back = facing.getOpposite();
        return new BlockPos(right.getOffsetX() * x + back.getOffsetX() * z, y, right.getOffsetZ() * x + back.getOffsetZ() * z);
    }

    public static List<BlockPos> cells(BlockPos anchor, Direction facing) {
        List<BlockPos> out = new ArrayList<>(18);
        for (int c = 0; c < 18; c++) out.add(anchor.add(offset(facing, c)));
        return out;
    }

    public static BlockPos anchor(BlockPos pos, BlockState state) {
        return pos.subtract(offset(state.get(FACING), state.get(CELL)));
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return OUTLINE.computeIfAbsent(state, s -> {
            BlockPos o = offset(s.get(FACING), s.get(CELL));
            return WHOLE.get(s.get(FACING)).offset(-o.getX(), -o.getY(), -o.getZ());
        });
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return COLLISION.computeIfAbsent(state, s ->
            VoxelShapes.combineAndSimplify(getOutlineShape(s, world, pos, context), VoxelShapes.fullCube(), BooleanBiFunction.AND));
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return state.get(CELL) == ANCHOR ? BlockRenderType.MODEL : BlockRenderType.INVISIBLE;
    }

    @Override
    public net.minecraft.block.entity.@org.jetbrains.annotations.Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(CELL) == ANCHOR ? new LargeForgeBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends net.minecraft.block.entity.BlockEntity> net.minecraft.block.entity.BlockEntityTicker<T> getTicker(World world, BlockState state,
            net.minecraft.block.entity.BlockEntityType<T> type) {
        if (!(world instanceof ServerWorld server) || state.get(CELL) != ANCHOR
            || type != net.sevenstars.middleearth.features.smithing.SmithingBlockEntities.LARGE_FORGE) return null;
        return (w, pos, s, forge) -> LargeForgeBlockEntity.tick(server, pos, s, (LargeForgeBlockEntity) forge);
    }

    /** Lights or puts out every cell of the forge anchored at {@code anchor}. */
    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!state.get(LIT) || state.get(CELL) != ANCHOR) return;
        Direction facing = state.get(FACING);
        Vec3d at = Vec3d.of(pos);
        if (random.nextDouble() < 0.15) {
            world.playSoundClient(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE, SoundCategory.BLOCKS, 1.0F, 1.0F, false);
        }
        // the fuelbox: flames just out of its mouth, down in the painted fire (px, anchor-relative, front to the north);
        // the coal bed above has its own fire texture and throws none
        Vec3d arch = at.add(ForgeStation.turn(3 + random.nextDouble() * 10, -15 + random.nextDouble() * 3, -0.3, facing));
        world.addParticleClient(ParticleTypes.FLAME, arch.x, arch.y, arch.z, 0, 0, 0);
        if (random.nextInt(3) == 0) world.addParticleClient(ParticleTypes.SMOKE, arch.x, arch.y + 0.1, arch.z, 0, 0, 0);
        // the chimney's flue; cosy smoke skips the Particles setting, so check it here
        if (ParticleBudget.minimal()) return;
        Vec3d flue = at.add(ForgeStation.turn(8, 32, 24, facing));
        world.addImportantParticleClient(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, flue.x + (random.nextDouble() - 0.5) * 0.25, flue.y + random.nextDouble() * 0.3,
            flue.z + (random.nextDouble() - 0.5) * 0.25, 0, 0.07, 0);
    }

    public static void setLit(World world, BlockPos anchor, BlockState state, boolean lit) {
        for (BlockPos c : cells(anchor, state.get(FACING))) {
            BlockState at = world.getBlockState(c);
            if (at.getBlock() instanceof LargeForgeBlock && at.get(LIT) != lit) world.setBlockState(c, at.with(LIT, lit), Block.NOTIFY_ALL);
        }
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient() && !player.isCreative()) {
            BlockPos anchor = anchor(pos, state);
            ItemScatterer.spawn(world, anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5, new ItemStack(SmithingItems.LARGE_FORGE));
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        if (clearing) return;
        clearing = true;
        try {
            for (BlockPos c : cells(anchor(pos, state), state.get(FACING))) {
                if (!c.equals(pos) && world.getBlockState(c).isOf(this)) world.setBlockState(c, net.minecraft.block.Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            }
        } finally {
            clearing = false;
        }
    }
}

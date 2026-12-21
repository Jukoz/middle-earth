package net.sevenstars.middleearth.features.cooking.showpiece;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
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

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** An invisible block of a showpiece's footprint; outlines, clicks and breaking all go to the core. */
public class ShowpiecePartBlock extends HorizontalFacingBlock {
    public static final IntProperty PART = IntProperty.of("part", 0, 15);
    private final Supplier<Showpiece> showpiece;
    private final Supplier<Block> coreBlock;
    // shapes depend on the state alone, so each is worked out once
    private final Map<BlockState, VoxelShape> outlines = new ConcurrentHashMap<>(), collisions = new ConcurrentHashMap<>();

    public ShowpiecePartBlock(Settings settings, Supplier<Showpiece> showpiece, Supplier<Block> coreBlock) {
        super(settings);
        this.showpiece = showpiece;
        this.coreBlock = coreBlock;
        setDefaultState(getDefaultState().with(PART, 0).with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return createCodec(settings -> new ShowpiecePartBlock(settings, showpiece, coreBlock));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING);
    }

    private BlockPos offset(BlockState state) {
        int part = state.get(PART);
        return part < showpiece.get().partCount() ? showpiece.get().offset(part, state.get(FACING)) : BlockPos.ORIGIN;
    }

    private BlockPos core(BlockState state, BlockPos pos) {
        return pos.subtract(offset(state));
    }

    private boolean hasCore(BlockView world, BlockState state, BlockPos pos) {
        BlockState core = world.getBlockState(core(state, pos));
        return core.isOf(coreBlock.get()) && core.get(FACING) == state.get(FACING);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean isTransparent(BlockState state) {
        return true;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return outlines.computeIfAbsent(state, s -> {
            BlockPos off = offset(s);
            return showpiece.get().shape(s.get(FACING)).offset(-off.getX(), -off.getY(), -off.getZ());
        });
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return collisions.computeIfAbsent(state, s -> showpiece.get().slice(s.get(FACING), offset(s)));
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!hasCore(world, state, pos)) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        BlockPos core = core(state, pos);
        return world.getBlockState(core).onUseWithItem(stack, world, player, hand, hit.withBlockPos(core));
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!hasCore(world, state, pos)) return ActionResult.PASS;
        BlockPos core = core(state, pos);
        return world.getBlockState(core).onUse(world, player, hit.withBlockPos(core));
    }

    @Override
    protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        return coreBlock.get().asItem().getDefaultStack();
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        // a creative player takes the whole piece down without a drop
        if (player.isCreative() && hasCore(world, state, pos))
            world.setBlockState(core(state, pos), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        if (hasCore(world, state, pos)) world.breakBlock(core(state, pos), true);
        super.onStateReplaced(state, world, pos, moved);
    }
}

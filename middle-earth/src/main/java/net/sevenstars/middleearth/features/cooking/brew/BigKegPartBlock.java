package net.sevenstars.middleearth.features.cooking.brew;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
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
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

/** One of the 26 invisible blocks around a big keg's centre; it only passes clicks and breaking on to the centre. */
public class BigKegPartBlock extends Block {
    private final net.sevenstars.middleearth.perf.ShapeMemo middleearth$collisionShapeMemo = new net.sevenstars.middleearth.perf.ShapeMemo();

    public static final IntProperty PART = IntProperty.of("part", 0, 26);

    public BigKegPartBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(PART, 0));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return createCodec(BigKegPartBlock::new);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    public static BlockPos core(BlockState state, BlockPos pos) {
        return pos.subtract(BigKegBlock.offset(state.get(PART)));
    }

    private static @Nullable BlockState coreState(BlockView world, BlockState state, BlockPos pos) {
        BlockState core = world.getBlockState(core(state, pos));
        return core.getBlock() instanceof BigKegBlock ? core : null;
    }

    // the cask spans 27 blocks; full-cube parts would shade every face black
    @Override
    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean isTransparent(BlockState state) {
        return true;
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        BlockState core = coreState(world, state, pos);
        if (core == null) return VoxelShapes.fullCube();
        BlockPos off = BigKegBlock.offset(state.get(PART));
        return BigKegBlock.shape(core.get(KegBlock.FACING)).offset(-off.getX(), -off.getY(), -off.getZ());
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = middleearth$collisionShapeMemo.get(state);
        return shape != null ? shape : middleearth$collisionShapeMemo.put(state, middleearth$computeCollisionShape(state));
    }

    private VoxelShape middleearth$computeCollisionShape(BlockState state) {
        return VoxelShapes.fullCube();
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        BlockState core = coreState(world, state, pos);
        if (core == null) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        return core.onUseWithItem(stack, world, player, hand, hit.withBlockPos(core(state, pos)));
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        BlockState core = coreState(world, state, pos);
        if (core == null) return ActionResult.PASS;
        return core.onUse(world, player, hit.withBlockPos(core(state, pos)));
    }

    @Override
    protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(BrewItems.BIG_KEG);
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        // a creative player takes the whole keg down without a drop
        if (player.isCreative() && coreState(world, state, pos) != null) {
            world.setBlockState(core(state, pos), net.minecraft.block.Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        if (coreState(world, state, pos) != null) world.breakBlock(core(state, pos), true);
        super.onStateReplaced(state, world, pos, moved);
    }
}

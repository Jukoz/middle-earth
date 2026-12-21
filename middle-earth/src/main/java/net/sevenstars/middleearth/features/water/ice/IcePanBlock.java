package net.sevenstars.middleearth.features.water.ice;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.IceBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCollisionHandler;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.features.water.RiverFlow;

/**
 * A floating pancake of river ice, lying on the water like a lily pad: thin, a little slippery, broken by boats and
 * gone when the water under it goes. SIZE picks the pan's texture; FACING turns the model so its slowly sliding
 * texture runs downstream. In Middle-earth the river ice ticker forms and melts pans; elsewhere they thaw in warm biomes.
 */
public class IcePanBlock extends Block {
    public static final MapCodec<IcePanBlock> CODEC = createCodec(IcePanBlock::new);
    public static final IntProperty SIZE = IntProperty.of("size", 0, 2);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.createCuboidShape(0, 0, 0, 16, 1.5, 16);

    public IcePanBlock(AbstractBlock.Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(SIZE, 1).with(FACING, Direction.SOUTH));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(SIZE, FACING);
    }

    /** a pan drifting downstream where the river runs, else the way the placer faces */
    public static BlockState drifting(BlockState state, int x, int z, Direction fallback) {
        float[] flow = RiverFlow.at(x, z);
        Direction d = flow == null ? fallback : Direction.getFacing(flow[0], 0, flow[1]);
        return state.with(FACING, d.getAxis().isHorizontal() ? d : fallback);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos pos = ctx.getBlockPos();
        return drifting(getDefaultState(), pos.getX(), pos.getZ(), ctx.getHorizontalPlayerFacing());
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        FluidState below = world.getFluidState(pos.down());
        return below.getFluid() == Fluids.WATER || world.getBlockState(pos.down()).getBlock() instanceof IceBlock;
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos, Direction direction,
                                                   BlockPos neighborPos, BlockState neighborState, Random random) {
        if (direction == Direction.DOWN && !canPlaceAt(state, world, pos)) return Blocks.AIR.getDefaultState();
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, EntityCollisionHandler handler, boolean intersects) {
        super.onEntityCollision(state, world, pos, entity, handler, intersects);
        if (world instanceof ServerWorld && entity instanceof AbstractBoatEntity) world.breakBlock(pos, true, entity);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // in Middle-earth the river ice ticker decides; elsewhere a pan thaws where snow wouldn't lie, or by a lamp
        if (DimensionRegistryME.isInMiddleEarth(world)) {
            if (world.getLightLevel(LightType.BLOCK, pos) > 11) world.removeBlock(pos, false);
            return;
        }
        if (world.getLightLevel(LightType.BLOCK, pos) > 11 || !world.getBiome(pos).value().isCold(pos, world.getSeaLevel()))
            world.removeBlock(pos, false);
    }
}

package net.sevenstars.middleearth.block.special.candles;

import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;


public class CeramicLampBlock extends CandleHolderBlock {
    private static final VoxelShape SHAPE;
    private static final Vec3d PARTICLE_OFFSET = new Vec3d(8.0, 7.0, 13.5).multiply(0.0625);

    public CeramicLampBlock(Settings settings) {
        super(settings);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState blockState = super.getPlacementState(ctx);
        if(blockState == null) return null;
        return blockState.with(Properties.HORIZONTAL_FACING, blockState.get(HORIZONTAL_FACING).getOpposite());
    }

    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(LIT)) {
            int quarter = state.get(HORIZONTAL_FACING).getHorizontalQuarterTurns();
            Vec3d rotatedOffset = PARTICLE_OFFSET.add(-0.5, -0.5, -0.5).rotateY(quarter * -90 * ((float)Math.PI / 180)).add(0.5, 0.5, 0.5);
            spawnCandleParticles(world, rotatedOffset.add(pos.getX(), pos.getY(), pos.getZ()), random);
        }
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    static {
        SHAPE = VoxelShapes.union(Block.createCuboidShape(5, 0, 5, 11, 2.0, 11));
    }
}

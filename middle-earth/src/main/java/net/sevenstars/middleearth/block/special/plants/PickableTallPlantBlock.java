package net.sevenstars.middleearth.block.special.plants;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** A two-block wild plant picked from either half; both halves always share one picked state and grow back together. */
public class PickableTallPlantBlock extends CustomTallPlantBlock {
    private final WildHarvest harvest;

    public PickableTallPlantBlock(Settings settings, boolean random, WildHarvest harvest) {
        super(settings, random);
        this.harvest = harvest;
        this.setDefaultState(this.stateManager.getDefaultState().with(WildHarvest.PICKED, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(WildHarvest.PICKED);
    }

    private static BlockPos lower(BlockState state, BlockPos pos) {
        return state.get(HALF) == DoubleBlockHalf.UPPER ? pos.down() : pos;
    }

    private void setPicked(World world, BlockPos lower, boolean picked) {
        BlockState bottom = world.getBlockState(lower);
        BlockState top = world.getBlockState(lower.up());
        if (bottom.isOf(this)) world.setBlockState(lower, bottom.with(WildHarvest.PICKED, picked), Block.NOTIFY_LISTENERS);
        if (top.isOf(this)) world.setBlockState(lower.up(), top.with(WildHarvest.PICKED, picked), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        ActionResult result = harvest.pick(state, world, pos, player, () -> setPicked(world, lower(state, pos), true));
        return result == ActionResult.PASS ? super.onUse(state, world, pos, player, hit) : result;
    }

    @Override
    public boolean hasRandomTicks(BlockState state) {
        return state.get(WildHarvest.PICKED) && state.get(HALF) == DoubleBlockHalf.LOWER;
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (WildHarvest.regrows(state, world, pos.up(), random)) {
            setPicked(world, pos, false);
        }
    }

    @Override
    public void grow(ServerWorld world, Random random, BlockPos pos, BlockState state) {
        if (state.get(WildHarvest.PICKED)) {
            setPicked(world, lower(state, pos), false);
        } else {
            super.grow(world, random, pos, state);
        }
    }
}

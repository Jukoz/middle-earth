package net.sevenstars.middleearth.block.special.plants;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** A wild crop that can be picked by hand and grows back; breaking it still gives the plant, seeds and produce as before. */
public class PickableWildCropBlock extends WildCropBlock {
    private final WildHarvest harvest;

    public PickableWildCropBlock(Settings settings, WildHarvest harvest) {
        super(settings);
        this.harvest = harvest;
        this.setDefaultState(this.stateManager.getDefaultState().with(WildHarvest.PICKED, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(WildHarvest.PICKED);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        ActionResult result = harvest.pick(state, world, pos, player,
                () -> world.setBlockState(pos, state.with(WildHarvest.PICKED, true), Block.NOTIFY_LISTENERS));
        return result == ActionResult.PASS ? super.onUse(state, world, pos, player, hit) : result;
    }

    @Override
    public boolean hasRandomTicks(BlockState state) {
        return state.get(WildHarvest.PICKED);
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (WildHarvest.regrows(state, world, pos, random)) {
            world.setBlockState(pos, state.with(WildHarvest.PICKED, false), Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    public void grow(ServerWorld world, Random random, BlockPos pos, BlockState state) {
        if (state.get(WildHarvest.PICKED)) {
            world.setBlockState(pos, state.with(WildHarvest.PICKED, false), Block.NOTIFY_LISTENERS);
        } else {
            super.grow(world, random, pos, state);
        }
    }
}

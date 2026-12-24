package net.sevenstars.middleearth.features.wildlife;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Fertilizable;
import net.minecraft.block.PlantBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.sevenstars.middleearth.block.special.plants.WildHarvest;

/** A salt-flat succulent: grows on sand, gravel and the shore soils as well as dirt. Its tips are snipped by hand and grow back. */
public class SamphireBlock extends PlantBlock implements Fertilizable {
    public static final MapCodec<SamphireBlock> CODEC = createCodec(SamphireBlock::new);
    private static final WildHarvest HARVEST = WildHarvest.snip(() -> EastPlants.SAMPHIRE.asItem(), 2);

    public SamphireBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(WildHarvest.PICKED, false));
    }

    @Override
    protected MapCodec<? extends PlantBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return ShoreBerryBushBlock.isShoreGround(floor);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(WildHarvest.PICKED);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        ActionResult result = HARVEST.pick(state, world, pos, player,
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
    public boolean isFertilizable(WorldView world, BlockPos pos, BlockState state) {
        return state.get(WildHarvest.PICKED);
    }

    @Override
    public boolean canGrow(World world, Random random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void grow(ServerWorld world, Random random, BlockPos pos, BlockState state) {
        world.setBlockState(pos, state.with(WildHarvest.PICKED, false), Block.NOTIFY_LISTENERS);
    }
}

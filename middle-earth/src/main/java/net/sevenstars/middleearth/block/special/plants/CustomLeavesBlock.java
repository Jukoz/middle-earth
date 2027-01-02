package net.sevenstars.middleearth.block.special.plants;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.TintedParticleLeavesBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CustomLeavesBlock extends TintedParticleLeavesBlock {
    final protected boolean castShadow;

    public CustomLeavesBlock(float f, Settings settings, boolean castShadow) {
        super(f, settings);
        this.castShadow = castShadow;
    }

    @Override
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        world.setBlockState(pos, updateDistanceFromLogs(state, world, pos), Block.NOTIFY_ALL);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return !state.get(PERSISTENT);
    }

    // Tree generation and block updates only go through the six faces, so the stored distance of leaves that
    // touch diagonally can be wrong either way
    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (leadsToLog(state, world, pos)) return;

        BlockState updated = state.with(DISTANCE, findDistanceFromLogs(world, pos));
        if (shouldDecay(updated)) {
            super.randomTick(updated, world, pos, random);
        } else {
            world.setBlockState(pos, updated, Block.NOTIFY_ALL);
        }
    }

    // Follows the stored distances down to a log, much cheaper than the full search
    private static boolean leadsToLog(BlockState state, ServerWorld world, BlockPos start) {
        if (state.get(DISTANCE) == MAX_DISTANCE) return false;

        BlockPos pos = start;
        for (int distance = state.get(DISTANCE) - 1; distance >= 0; distance--) {
            pos = findNeighborAtDistance(world, pos, distance);
            if (pos == null) return false;
        }
        return true;
    }

    private static Iterable<BlockPos> neighbors(BlockPos pos) {
        return BlockPos.iterate(pos.add(-1, -1, -1), pos.add(1, 1, 1));
    }

    @Nullable
    private static BlockPos findNeighborAtDistance(ServerWorld world, BlockPos pos, int distance) {
        for (BlockPos neighbor : neighbors(pos)) {
            if (getDistanceFromLog(world.getBlockState(neighbor)) == distance) return neighbor.toImmutable();
        }
        return null;
    }

    private static int findDistanceFromLogs(ServerWorld world, BlockPos start) {
        Set<BlockPos> visited = new HashSet<>();
        List<BlockPos> frontier = List.of(start);
        visited.add(start);
        for (int distance = 1; distance < MAX_DISTANCE && !frontier.isEmpty(); distance++) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos pos : frontier) {
                for (BlockPos neighbor : neighbors(pos)) {
                    if (visited.contains(neighbor)) continue;
                    BlockState neighborState = world.getBlockState(neighbor);
                    if (neighborState.isIn(BlockTags.LOGS)) return distance;
                    if (neighborState.getBlock() instanceof LeavesBlock) {
                        BlockPos immutable = neighbor.toImmutable();
                        visited.add(immutable);
                        next.add(immutable);
                    }
                }
            }
            frontier = next;
        }
        return MAX_DISTANCE;
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        int i;
        if (state.get(WATERLOGGED)) {
            tickView.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        }
        if ((i = getDistanceFromLog(neighborState) + 1) != 1 || state.get(DISTANCE) != i) {
            tickView.scheduleBlockTick(pos, this, 1);
        }
        return state;
    }

    private static BlockState updateDistanceFromLogs(BlockState state, WorldAccess world, BlockPos pos) {
        int i = MAX_DISTANCE;
        for (BlockPos neighbor : neighbors(pos)) {
            if (neighbor.equals(pos)) continue;
            i = Math.min(i, getDistanceFromLog(world.getBlockState(neighbor)) + 1);
            if (i == 1) break;
        }

        return state.with(DISTANCE, i);
    }

    private static int getDistanceFromLog(BlockState state) {
        return LeavesBlock.getOptionalDistanceFromLog(state).orElse(MAX_DISTANCE);
    }

    @Override
    protected int getOpacity(BlockState state) {
        if(castShadow) return super.getOpacity(state);
        return 0;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        FluidState fluidState = ctx.getWorld().getFluidState(ctx.getBlockPos());
        BlockState blockState = (this.getDefaultState().with(PERSISTENT, true)).with(WATERLOGGED, fluidState.getFluid() == Fluids.WATER);
        return updateDistanceFromLogs(blockState, ctx.getWorld(), ctx.getBlockPos());
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (stack.isOf(Items.BONE_MEAL) && state.isOf(WoodBlockSetRegistryME.MALLORN_SET.leaves) && player.canModifyBlocks()) {
            world.setBlockState(pos, NatureBlockRegistryME.FLOWERING_MALLORN_LEAVES.getStateWithProperties(state));
            stack.decrementUnlessCreative(1, player);
            return ActionResult.SUCCESS;
        }
        return super.onUseWithItem(stack, state, world, pos, player, hand, hit);
    }
}

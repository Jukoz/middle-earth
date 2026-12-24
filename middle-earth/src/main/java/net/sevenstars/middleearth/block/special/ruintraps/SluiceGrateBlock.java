package net.sevenstars.middleearth.block.special.ruintraps;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// An iron grate set in the wall, the old cistern behind it. Sprung, it bursts open and the room floods: still water
// rises a layer at a time, up to the grate's own height, through the air connected to the cell in front of it. A moment
// before, water gurgles behind the bars and drips from them
public class SluiceGrateBlock extends Block implements LooseFlagstoneBlock.TrapTarget {
    public static final MapCodec<SluiceGrateBlock> CODEC = createCodec(SluiceGrateBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final IntProperty FLOOD = IntProperty.of("flood", 0, 8);   // 0 shut, 1..7 rising, 8 spent
    private static final int DEPTH = 6;
    private static final int REACH = 12;
    private static final int MAX_CELLS = 600;
    private static final int INTERVAL = 12;

    public SluiceGrateBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(FLOOD, 0));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, FLOOD);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Override
    public void spring(ServerWorld world, BlockPos pos, BlockState state) {
        if (state.get(FLOOD) > 0) return;
        world.setBlockState(pos, state.with(FLOOD, 1), Block.NOTIFY_ALL);
        world.playSound(null, pos, SoundEvents.BLOCK_IRON_DOOR_OPEN, SoundCategory.BLOCKS, 1.5f, 0.5f);
        world.scheduleBlockTick(pos, this, 4);
    }

    @Override
    public void warn(ServerWorld world, BlockPos pos, BlockState state) {
        if (state.get(FLOOD) > 0) return;
        Direction facing = state.get(FACING);
        world.playSound(null, pos, SoundEvents.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundCategory.BLOCKS, 2.0f, 0.5f);
        world.playSound(null, pos, SoundEvents.BLOCK_POINTED_DRIPSTONE_DRIP_WATER, SoundCategory.BLOCKS, 1.0f, 0.8f);
        world.spawnParticles(ParticleTypes.FALLING_WATER, pos.getX() + 0.5 + facing.getOffsetX() * 0.55, pos.getY() + 0.3, pos.getZ() + 0.5 + facing.getOffsetZ() * 0.55,
                10, 0.3, 0.2, 0.3, 0.0);
    }

    // each step floods the connected air up to one layer higher than the last
    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int flood = state.get(FLOOD);
        if (flood == 0 || flood == 8) return;
        int top = pos.getY() - DEPTH + flood;
        for (BlockPos cell : connectedAir(world, pos.offset(state.get(FACING)), Math.min(top, pos.getY()), pos)) {
            world.setBlockState(cell, Blocks.WATER.getDefaultState(), Block.NOTIFY_ALL);
        }
        world.playSound(null, pos, SoundEvents.BLOCK_WATER_AMBIENT, SoundCategory.BLOCKS, 2.0f, 0.6f);
        boolean done = top >= pos.getY();
        world.setBlockState(pos, state.with(FLOOD, done ? 8 : flood + 1), Block.NOTIFY_ALL);
        if (!done) world.scheduleBlockTick(pos, this, INTERVAL);
    }

    // air (or flowing water) joined to start, at or below top and within reach of the grate
    private static List<BlockPos> connectedAir(ServerWorld world, BlockPos start, int top, BlockPos grate) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && found.size() < MAX_CELLS) {
            BlockPos at = queue.poll();
            if (at.getY() > top || Math.abs(at.getX() - grate.getX()) > REACH || Math.abs(at.getZ() - grate.getZ()) > REACH) continue;
            BlockState state = world.getBlockState(at);
            boolean open = state.isAir() || state.isOf(Blocks.WATER) && !state.getFluidState().isStill();
            if (!open && !state.isOf(Blocks.WATER)) continue;
            if (open) found.add(at);
            for (Direction direction : Direction.values()) {
                BlockPos next = at.offset(direction);
                if (seen.add(next)) queue.add(next);
            }
        }
        return found;
    }
}

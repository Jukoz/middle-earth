package net.sevenstars.middleearth.features.npcs.pathing;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.sevenstars.middleearth.block.special.LargeDoorBlock;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.settlement.Mark;
import net.sevenstars.middleearth.features.npcs.settlement.Marks;
import org.jetbrains.annotations.Nullable;

// What an NPC may open, for the path rules and the open goal alike. All four kinds are open or shut by Properties.OPEN
public enum Openable {
    DOOR, LARGE_DOOR, GATE, HATCH;

    // The kinds that do not depend on what is under them, whether shut or open; null for anything else, an iron door among it
    @Nullable
    public static Openable of(BlockState state) {
        Block block = state.getBlock();
        if(block instanceof DoorBlock)
            return DoorBlock.canOpenByHand(state) ? DOOR : null;
        if(block instanceof LargeDoorBlock)
            return LARGE_DOOR;
        return block instanceof FenceGateBlock ? GATE : null;
    }

    // As above, and a wooden trapdoor right above a ladder it lines up with is a hatch: the ladder goes on through it when it is open
    @Nullable
    public static Openable of(BlockState state, BlockState below) {
        Openable kind = of(state);
        if(kind != null)
            return kind;
        boolean hatch = state.getBlock() instanceof TrapdoorBlock trapdoor && trapdoor.getBlockSetType().canOpenByHand()
                && below.isIn(BlockTags.CLIMBABLE) && below.contains(Properties.HORIZONTAL_FACING) && below.get(Properties.HORIZONTAL_FACING) == state.get(TrapdoorBlock.FACING);
        return hatch ? HATCH : null;
    }

    // Prisoners open nothing, and no npc opens a door marked off limits
    public boolean mayOpen(NpcEntity npc, BlockView world, BlockPos pos, BlockState state) {
        return !npc.isPrisoner() && Marks.at(npc.getEntityWorld(), markedAt(pos, state)).filter(Mark.OFF_LIMITS::equals).isEmpty();
    }

    // The cell the thing is opened and shut at: a large door's origin, else where it stands
    public BlockPos anchor(BlockPos pos, BlockState state) {
        return this == LARGE_DOOR ? ((LargeDoorBlock) state.getBlock()).getOrigin(pos, state) : pos;
    }

    // Its one cell that carries a mark: a door's lower half
    public BlockPos markedAt(BlockPos pos, BlockState state) {
        return this == DOOR && state.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.down() : anchor(pos, state);
    }

    // The cells it fills when shut, a door's upper half included
    public Box shutBox(BlockPos anchor, BlockState state) {
        return switch(this) {
            case LARGE_DOOR -> ((LargeDoorBlock) state.getBlock()).getShutBox(anchor, state);
            case DOOR -> new Box(anchor).stretch(0, 1, 0);
            default -> new Box(anchor);
        };
    }

    // Does what the block's own use does for the opener. False when a large door has no room to swing; a hatch is flipped, so its state has to differ
    public boolean setOpen(Entity opener, World world, BlockState state, BlockPos pos, boolean open) {
        Block block = state.getBlock();
        switch(this) {
            case LARGE_DOOR -> {
                return ((LargeDoorBlock) block).setOpen(opener, world, state, pos, open);
            }
            case DOOR -> ((DoorBlock) block).setOpen(opener, world, state, pos, open);
            case HATCH -> ((TrapdoorBlock) block).flip(state, world, pos, null);
            case GATE -> {
                // Opened it swings away from the opener
                Direction facing = opener.getHorizontalFacing();
                BlockState set = state.with(Properties.OPEN, open);
                if(open && state.get(FenceGateBlock.FACING) == facing.getOpposite())
                    set = set.with(FenceGateBlock.FACING, facing);
                world.setBlockState(pos, set, Block.NOTIFY_LISTENERS | Block.REDRAW_ON_MAIN_THREAD);
                FenceGateBlock gate = (FenceGateBlock) block;
                world.playSound(opener, pos, open ? gate.type.fenceGateOpen() : gate.type.fenceGateClose(), SoundCategory.BLOCKS, 1.0f, world.getRandom().nextFloat() * 0.1f + 0.9f);
                world.emitGameEvent(opener, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
            }
        }
        return true;
    }
}

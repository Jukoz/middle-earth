package net.sevenstars.middleearth.features.cooking.showpiece;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

/** Places a showpiece facing the player at the clicked spot, only when its whole footprint is free. */
public class ShowpieceItem extends BlockItem {
    private final Block part;

    public ShowpieceItem(Block core, Block part, Settings settings) {
        super(core, settings);
        this.part = part;
    }

    @Override
    public ActionResult place(ItemPlacementContext context) {
        World world = context.getWorld();
        BlockPos core = context.getBlockPos();
        Direction facing = context.getHorizontalPlayerFacing().getOpposite();
        Showpiece showpiece = ((ShowpieceBlock) getBlock()).showpiece();
        for (int i = -1; i < showpiece.partCount(); i++) {
            BlockPos at = i < 0 ? core : core.add(showpiece.offset(i, facing));
            if (!world.isInBuildLimit(at) || !world.getBlockState(at).canReplace(context)) return ActionResult.FAIL;
        }
        BlockState state = getBlock().getDefaultState().with(HorizontalFacingBlock.FACING, facing);
        if (!world.canPlace(state, core, ShapeContext.absent())) return ActionResult.FAIL;
        for (int i = 0; i < showpiece.partCount(); i++) {
            BlockState partState = part.getDefaultState().with(ShowpiecePartBlock.PART, i).with(HorizontalFacingBlock.FACING, facing);
            if (!world.canPlace(partState, core.add(showpiece.offset(i, facing)), ShapeContext.absent())) return ActionResult.FAIL;
        }
        if (!world.isClient()) {
            for (int i = 0; i < showpiece.partCount(); i++)
                world.setBlockState(core.add(showpiece.offset(i, facing)),
                    part.getDefaultState().with(ShowpiecePartBlock.PART, i).with(HorizontalFacingBlock.FACING, facing), Block.NOTIFY_ALL);
            world.setBlockState(core, state, Block.NOTIFY_ALL);
            PlayerEntity player = context.getPlayer();
            world.emitGameEvent(GameEvent.BLOCK_PLACE, core, GameEvent.Emitter.of(player, state));
            context.getStack().decrementUnlessCreative(1, player);
        }
        BlockSoundGroup sounds = state.getSoundGroup();
        world.playSound(context.getPlayer(), core, sounds.getPlaceSound(), SoundCategory.BLOCKS, (sounds.getVolume() + 1F) / 2F, sounds.getPitch() * 0.8F);
        return ActionResult.SUCCESS;
    }
}

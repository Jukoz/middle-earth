package net.sevenstars.middleearth.features.smithing.block.largeforge;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

/** Places the Large Forge's 18 cells at once, the clicked spot being its front middle on the ground, front toward the player. */
public class LargeForgeItem extends BlockItem {
    public LargeForgeItem(Block block, Settings settings) {
        super(block, settings);
    }

    @Override
    public ActionResult place(ItemPlacementContext context) {
        World world = context.getWorld();
        Direction facing = context.getHorizontalPlayerFacing().getOpposite();
        BlockPos anchor = context.getBlockPos().up();
        PlayerEntity player = context.getPlayer();
        for (BlockPos c : LargeForgeBlock.cells(anchor, facing)) {
            if (!world.getBlockState(c).isReplaceable() || !world.isInBuildLimit(c)) {
                if (player != null && !world.isClient()) player.sendMessage(Text.translatable("message.middle-earth.large_forge.no_room"), true);
                return ActionResult.FAIL;
            }
        }
        if (!world.isClient()) {
            BlockState base = getBlock().getDefaultState().with(LargeForgeBlock.FACING, facing);
            for (int cell = 0; cell < 18; cell++) {
                world.setBlockState(anchor.add(LargeForgeBlock.offset(facing, cell)), base.with(LargeForgeBlock.CELL, cell), Block.NOTIFY_ALL);
            }
            BlockState placed = world.getBlockState(anchor);
            world.playSound(null, anchor, placed.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1F, 0.8F);
            world.emitGameEvent(GameEvent.BLOCK_PLACE, anchor, GameEvent.Emitter.of(player, placed));
            if (player == null || !player.isCreative()) context.getStack().decrement(1);
        }
        return ActionResult.SUCCESS;
    }
}

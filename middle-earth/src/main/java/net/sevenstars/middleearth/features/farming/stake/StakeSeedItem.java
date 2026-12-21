package net.sevenstars.middleearth.features.farming.stake;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

import java.util.function.Supplier;

/** Seeds of a vine crop: they only take on a crop stake standing in farmland. */
public class StakeSeedItem extends Item {
    private final Supplier<Block> crop;

    public StakeSeedItem(Supplier<Block> crop, Settings settings) {
        super(settings);
        this.crop = crop;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        if (!(world.getBlockState(pos).getBlock() instanceof CropStakeBlock)) return ActionResult.PASS;
        BlockState planted = crop.get().getDefaultState();
        if (!planted.canPlaceAt(world, pos)) return ActionResult.FAIL;
        if (!world.isClient()) {
            PlayerEntity player = context.getPlayer();
            world.setBlockState(pos, planted, Block.NOTIFY_ALL);
            world.emitGameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Emitter.of(player, planted));
            context.getStack().decrementUnlessCreative(1, player);
        }
        world.playSound(context.getPlayer(), pos, SoundEvents.ITEM_CROP_PLANT, SoundCategory.BLOCKS, 1.0F, 1.0F);
        return ActionResult.SUCCESS;
    }
}

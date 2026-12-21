package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import java.util.function.Consumer;

/** Places a big keg with its centre one block above the clicked spot, only when all 27 blocks are free. */
public class BigKegItem extends BlockItem {
    public BigKegItem(Block block, Settings settings) {
        super(block, settings);
    }

    @Override
    public ActionResult place(ItemPlacementContext context) {
        World world = context.getWorld();
        BlockPos core = context.getBlockPos().up();
        for (int part = 0; part < 27; part++) {
            BlockPos at = core.add(BigKegBlock.offset(part));
            if (!world.isInBuildLimit(at) || !world.getBlockState(at).canReplace(context)) return ActionResult.FAIL;
        }
        if (!world.canPlace(getBlock().getDefaultState(), core, net.minecraft.block.ShapeContext.absent())) return ActionResult.FAIL;
        if (!world.isClient()) {
            BlockState state = getBlock().getDefaultState().with(KegBlock.FACING, context.getHorizontalPlayerFacing().getOpposite());
            for (int part = 0; part < 27; part++) {
                if (part == BigKegBlock.CORE) continue;
                world.setBlockState(core.add(BigKegBlock.offset(part)),
                    BrewBlocks.BIG_KEG_PART.getDefaultState().with(BigKegPartBlock.PART, part), Block.NOTIFY_ALL);
            }
            world.setBlockState(core, state, Block.NOTIFY_ALL);
            if (world.getBlockEntity(core) instanceof KegBlockEntity keg) keg.readComponents(context.getStack());
            PlayerEntity player = context.getPlayer();
            world.emitGameEvent(GameEvent.BLOCK_PLACE, core, GameEvent.Emitter.of(player, state));
            context.getStack().decrementUnlessCreative(1, player);
        }
        BlockSoundGroup sounds = getBlock().getDefaultState().getSoundGroup();
        world.playSound(context.getPlayer(), core, sounds.getPlaceSound(), SoundCategory.BLOCKS, (sounds.getVolume() + 1F) / 2F, sounds.getPitch() * 0.8F);
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent display, Consumer<Text> tooltip, TooltipType type) {
        Identifier wood = stack.get(Dorwinion.KEG_WOOD);
        if (wood != null) tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".keg.wood." + wood.getPath()).formatted(Formatting.GRAY));
    }
}

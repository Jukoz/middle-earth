package net.sevenstars.middleearth.features.generation.worldfeatures.tree;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME;
import net.sevenstars.middleearth.features.cooking.CookingItems;

/**
 * Stripping a cinnamon log or wood with an axe peels its bark off as cinnamon. Runs before the axe's own strip and
 * lets it carry on (PASS), so the log is stripped as usual; the bark falls on the side that was struck.
 */
public final class CinnamonBark {
    private CinnamonBark() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient() || player.isSpectator() || !player.getStackInHand(hand).isIn(ItemTags.AXES)) return ActionResult.PASS;
            BlockState state = world.getBlockState(hit.getBlockPos());
            var logs = WoodBlockSetRegistryME.CINNAMON_SET.logBlocks;
            if (!state.isOf(logs.log()) && !state.isOf(logs.wood())) return ActionResult.PASS;
            // the axe strips unless the off hand holds a shield and the player isn't sneaking (vanilla AxeItem)
            if (hand == net.minecraft.util.Hand.MAIN_HAND && player.getOffHandStack().isOf(net.minecraft.item.Items.SHIELD) && !player.shouldCancelInteraction()) return ActionResult.PASS;
            Direction side = hit.getSide();
            Block.dropStack(world, hit.getBlockPos(), side, new ItemStack(CookingItems.CINNAMON, 1 + world.getRandom().nextInt(2)));
            return ActionResult.PASS;
        });
    }
}

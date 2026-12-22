package net.sevenstars.middleearth.features.structureedit.item;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.structureedit.StructureEditItems;
import net.sevenstars.middleearth.features.structureedit.server.BuildSectionEditing;
import net.sevenstars.middleearth.features.structureedit.server.StructureEditing;

// Left-clicks pick plugs, seams and section corners, see BuildersToolSelection. Right-click on a plug turns it into its final-state block
public class BuildersToolItem extends Item {
    // Left-clicks never break blocks
    @Override
    public boolean canMine(ItemStack stack, BlockState state, World world, BlockPos pos, LivingEntity user) {
        return false;
    }

    public BuildersToolItem(Settings settings) {
        super(settings);
    }

    public static boolean isHeldBy(PlayerEntity player) {
        return player.getMainHandStack().isOf(StructureEditItems.BUILDERS_TOOL) || player.getOffHandStack().isOf(StructureEditItems.BUILDERS_TOOL);
    }

    public static boolean isInHand(PlayerEntity player, Hand hand) {
        return player.getStackInHand(hand).isOf(StructureEditItems.BUILDERS_TOOL);
    }

    // The client side of the click is in StructureEditClient
    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if(world.isClient() || !isInHand(player, hand))
                return ActionResult.PASS;
            // A plug keeps its own screen unless sneaking, which turns it into its final-state block
            if(world.getBlockState(hit.getBlockPos()).isOf(Blocks.JIGSAW) && player.isCreativeLevelTwoOp()) {
                if(!player.isSneaking())
                    return ActionResult.PASS;
                if(player instanceof ServerPlayerEntity serverPlayer && StructureEditing.mayEdit(player, hit.getBlockPos()))
                    BuildSectionEditing.unplug(serverPlayer.getEntityWorld(), serverPlayer, hit.getBlockPos());
                return ActionResult.SUCCESS;
            }
            return player.isCreativeLevelTwoOp() ? ActionResult.SUCCESS : ActionResult.FAIL;
        });
    }
}

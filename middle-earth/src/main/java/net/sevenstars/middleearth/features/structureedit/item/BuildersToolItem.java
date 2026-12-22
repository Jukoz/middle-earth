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
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.server.PlugJoins;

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
        return isInHand(player, Hand.MAIN_HAND) || isInHand(player, Hand.OFF_HAND);
    }

    public static boolean isInHand(PlayerEntity player, Hand hand) {
        return player.getStackInHand(hand).isOf(StructureEditItems.BUILDERS_TOOL);
    }

    // Both sides, so they agree on the click. The section screen is opened in StructureEditClient
    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if(!isInHand(player, hand))
                return ActionResult.PASS;
            if(!player.isCreativeLevelTwoOp())
                return ActionResult.FAIL;
            // A plug keeps its own screen unless sneaking, which turns it into its final-state block
            if(world.getBlockState(hit.getBlockPos()).isOf(Blocks.JIGSAW)) {
                if(!player.isSneaking())
                    return ActionResult.PASS;
                if(player instanceof ServerPlayerEntity builder && StructureEditing.mayEdit(builder, hit.getBlockPos()))
                    PlugJoins.unplug(builder.getEntityWorld(), builder, hit.getBlockPos());
            }
            return ActionResult.SUCCESS;
        });
    }
}

package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldEvents;

import java.util.List;

public class BlockBreaking {
    // Every extra block fires the break events too, without this they would set off more
    private static boolean breakingExtra;

    public static boolean canBreakExtra(PlayerEntity player, BlockState mined) {
        return !breakingExtra && !player.isCreative() && !player.isSneaking() && player.getMainHandStack().isSuitableFor(mined);
    }

    public static void breakExtra(PlayerEntity player, BlockState mined, List<BlockPos> positions) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            ItemStack stack = player.getMainHandStack();
            float hardness = mined.getBlock().getHardness();
            breakingExtra = true;
            try {
                for (BlockPos pos : positions) {
                    // The mined block only drops after this, so it needs the last use
                    if (stack.willBreakNextUse()) {
                        break;
                    }
                    breakBlock(serverPlayer, pos, stack, hardness);
                }
            } finally {
                breakingExtra = false;
            }
        }
    }

    private static void breakBlock(ServerPlayerEntity player, BlockPos pos, ItemStack stack, float hardness) {
        ServerWorld world = player.getEntityWorld();
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || !stack.isSuitableFor(state) || state.getBlock().getHardness() > hardness) {
            return;
        }

        // Spawn protection is only checked for the block the player clicked
        if (world.canEntityModifyAt(player, pos) && player.interactionManager.tryBreakBlock(pos)) {
            // The player's own game only shows the particles of the block it mined
            player.networkHandler.sendPacket(new WorldEventS2CPacket(WorldEvents.BLOCK_BROKEN, pos, Block.getRawIdFromState(state), false));
        }
    }
}

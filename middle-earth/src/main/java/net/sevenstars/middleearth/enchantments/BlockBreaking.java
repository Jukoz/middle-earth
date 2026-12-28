package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldEvents;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BlockBreaking {
    // Every extra block fires the break events too, without this they would set off more
    private static boolean breakingExtra;

    public static void afterBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        ItemStack stack = player.getMainHandStack();
        if (breakingExtra || !(player instanceof ServerPlayerEntity serverPlayer)
                || player.isCreative() || player.isSneaking() || !stack.isSuitableFor(state)) {
            return;
        }

        List<BlockPos> positions = new ArrayList<>(TreeFeller.findLogs(world, stack, pos, state));
        positions.addAll(Hewing.findBlocks(player, stack, pos));
        breakExtra(serverPlayer, stack, state.getBlock().getHardness(), positions);
    }

    private static void breakExtra(ServerPlayerEntity player, ItemStack stack, float hardness, List<BlockPos> positions) {
        breakingExtra = true;
        try {
            for (BlockPos pos : positions) {
                // The mined block only drops after this, so it needs the last use
                if (stack.willBreakNextUse()) {
                    break;
                }
                breakBlock(player, pos, stack, hardness);
            }
        } finally {
            breakingExtra = false;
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

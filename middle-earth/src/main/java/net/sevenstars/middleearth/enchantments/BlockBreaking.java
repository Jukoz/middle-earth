package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.block.utils.BlockUtilsME;

import java.util.List;

public class BlockBreaking {

    public static boolean canBreakExtra(PlayerEntity player, BlockState mined) {
        return !player.isCreative() && !player.isSneaking() && player.getMainHandStack().isSuitableFor(mined);
    }

    public static void breakExtra(PlayerEntity player, BlockState mined, List<BlockPos> positions) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            ItemStack stack = player.getMainHandStack();
            float hardness = mined.getBlock().getHardness();
            for (BlockPos pos : positions) {
                // The mined block only drops after this, so it needs the last use
                if (breaksNextBlock(stack)) {
                    return;
                }
                breakAndDamage(serverPlayer, pos, stack, hardness);
            }
        }
    }

    private static boolean breaksNextBlock(ItemStack stack) {
        ToolComponent tool = stack.get(DataComponentTypes.TOOL);
        return tool != null && stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() <= tool.damagePerBlock();
    }

    private static void breakAndDamage(ServerPlayerEntity player, BlockPos pos, ItemStack stack, float hardness) {
        ServerWorld world = player.getEntityWorld();
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || !stack.isSuitableFor(state) || state.getBlock().getHardness() > hardness) {
            return;
        }

        BlockEntity blockEntity = state.hasBlockEntity() ? world.getBlockEntity(pos) : null;
        if (!BlockUtilsME.canBreak(player, pos, state, blockEntity)) {
            return;
        }

        player.incrementStat(Stats.MINED.getOrCreateStat(state.getBlock()));
        Block.dropStacks(state, world, pos, blockEntity, player, stack);
        world.breakBlock(pos, false, player);
        stack.postMine(world, state, pos, player);
    }
}

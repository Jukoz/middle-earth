package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Collection;

public class BlockBreaking {

    public static void breakExtra(World world, PlayerEntity player, BlockState mined, Collection<BlockPos> positions) {
        ItemStack stack = player.getMainHandStack();
        if (player.isCreative() || player.isSneaking() || !isRightTool(stack, mined)) {
            return;
        }

        float hardness = mined.getBlock().getHardness();
        for (BlockPos pos : positions) {
            breakAndDamage(world, player, pos, stack, hardness);
        }
    }

    private static void breakAndDamage(World world, PlayerEntity player, BlockPos pos, ItemStack stack, float hardness) {
        BlockState state = world.getBlockState(pos);
        // The tool is checked for every block, it can break partway through
        if (state.isAir() || !isRightTool(stack, state) || state.getBlock().getHardness() > hardness) {
            return;
        }

        BlockEntity blockEntity = state.hasBlockEntity() ? world.getBlockEntity(pos) : null;
        if (!BlockProtection.canBreak(world, player, pos, state, blockEntity)) {
            return;
        }

        player.incrementStat(Stats.MINED.getOrCreateStat(state.getBlock()));
        Block.dropStacks(state, world, pos, blockEntity, player, stack);
        world.breakBlock(pos, false, player);
        stack.postMine(world, state, pos, player);
    }

    private static boolean isRightTool(ItemStack stack, BlockState state) {
        ToolComponent tool = stack.get(DataComponentTypes.TOOL);
        return tool != null && tool.isCorrectForDrops(state);
    }
}

package net.sevenstars.middleearth.enchantments;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;

public class Hewing {

    public static List<BlockPos> findBlocks(PlayerEntity player, ItemStack stack, BlockPos mined) {
        int level = EnchantmentsME.getLevel(player.getEntityWorld(), EnchantmentsME.HEWING, stack);
        Direction facing = player.getHorizontalFacing();
        Direction along = player.getFacing().getAxis().isVertical() ? facing : Direction.UP;
        return BlockArea.around(mined, along, facing.rotateYClockwise(), level);
    }
}

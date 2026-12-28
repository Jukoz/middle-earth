package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class Hewing {

    public static void afterBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        int level = EnchantmentsME.getLevel(world, EnchantmentsME.HEWING, player.getMainHandStack());
        if (level == 0 || !BlockBreaking.canBreakExtra(player, state)) {
            return;
        }

        Direction facing = player.getHorizontalFacing();
        Direction along = player.getFacing().getAxis().isVertical() ? facing : Direction.UP;
        BlockBreaking.breakExtra(player, state, BlockArea.of(pos, along, facing.rotateYClockwise(), level));
    }
}

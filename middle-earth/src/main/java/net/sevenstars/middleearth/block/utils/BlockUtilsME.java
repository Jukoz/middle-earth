package net.sevenstars.middleearth.block.utils;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class BlockUtilsME {

    public static boolean pickUp(World world, BlockPos pos, PlayerEntity player, ItemStack item) {
        if (!player.getMainHandStack().isEmpty() || player.isInCreativeMode() || !player.canModifyBlocks()) return false;

        world.removeBlock(pos, false);
        player.equipStack(EquipmentSlot.MAINHAND, item);
        world.playSound(null, pos.getX(), pos.getY(), pos.getZ(), SoundEvents.ENTITY_CHICKEN_EGG, SoundCategory.BLOCKS, 0.5f, world.random.nextFloat() * 0.1f - 1.0f);
        return true;
    }
}

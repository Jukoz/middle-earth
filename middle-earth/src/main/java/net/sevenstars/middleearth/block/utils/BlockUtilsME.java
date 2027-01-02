package net.sevenstars.middleearth.block.utils;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class BlockUtilsME {

    public static boolean pickUp(World world, BlockPos pos, PlayerEntity player, ItemStack item) {
        if (!player.getMainHandStack().isEmpty() || player.isInCreativeMode() || !player.canModifyBlocks()) return false;

        world.removeBlock(pos, false);
        player.equipStack(EquipmentSlot.MAINHAND, item);
        world.playSound(null, pos.getX(), pos.getY(), pos.getZ(), SoundEvents.ENTITY_CHICKEN_EGG, SoundCategory.BLOCKS, 0.5f, world.random.nextFloat() * 0.1f - 1.0f);
        return true;
    }

    // Vanilla and claim mods only check the block the player clicked
    // Fires Fabric's break events, so ask once, right before breaking
    public static boolean canBreak(ServerPlayerEntity player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        ServerWorld world = player.getEntityWorld();
        if (!world.canEntityModifyAt(player, pos) || player.isBlockBreakingRestricted(world, pos, player.getGameMode())) {
            return false;
        }
        if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(world, player, pos, state, blockEntity)) {
            PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(world, player, pos, state, blockEntity);
            return false;
        }
        return true;
    }
}

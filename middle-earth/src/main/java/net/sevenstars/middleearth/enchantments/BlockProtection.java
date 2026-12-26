package net.sevenstars.middleearth.enchantments;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class BlockProtection {
    // Spawn protection, world border, adventure mode and claim mods don't check blocks broken by an enchantment
    public static boolean canBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return world.canEntityModifyAt(player, pos)
                && !player.isBlockBreakingRestricted(world, pos, player.getGameMode())
                && PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(world, player, pos, state, blockEntity);
    }
}

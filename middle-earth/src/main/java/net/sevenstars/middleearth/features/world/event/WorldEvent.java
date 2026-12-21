package net.sevenstars.middleearth.features.world.event;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

/** One player action. Fields a type doesn't use are null or empty. */
public record WorldEvent(WorldEventType type, ServerPlayerEntity player, @Nullable Entity target, ItemStack stack,
                         @Nullable BlockPos pos, @Nullable BlockState state, @Nullable Identifier region) {

    public static WorldEvent kill(ServerPlayerEntity player, Entity victim) {
        return new WorldEvent(WorldEventType.KILL, player, victim, ItemStack.EMPTY, victim.getBlockPos(), null, null);
    }

    public static WorldEvent item(WorldEventType type, ServerPlayerEntity player, ItemStack stack) {
        return new WorldEvent(type, player, null, stack, null, null, null);
    }

    public static WorldEvent block(WorldEventType type, ServerPlayerEntity player, BlockPos pos, BlockState state) {
        return new WorldEvent(type, player, null, ItemStack.EMPTY, pos.toImmutable(), state, null);
    }

    public static WorldEvent region(ServerPlayerEntity player, Identifier region) {
        return new WorldEvent(WorldEventType.REGION_ENTER, player, null, ItemStack.EMPTY, player.getBlockPos(), null, region);
    }

    public static WorldEvent withEntity(WorldEventType type, ServerPlayerEntity player, Entity target, ItemStack stack) {
        return new WorldEvent(type, player, target, stack, target.getBlockPos(), null, null);
    }
}

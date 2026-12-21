package net.sevenstars.middleearth.wheel;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.jetbrains.annotations.Nullable;

/** Everything a wheel hook may look at, built on the server for one player and one target. */
public record WheelContext(ServerPlayerEntity player, ServerWorld world, WheelTarget target, BlockState state,
                           @Nullable BlockEntity blockEntity, @Nullable Entity entity) {

    /** The context for a target, or null when the player can't reach it (or it is gone). */
    public static @Nullable WheelContext of(ServerPlayerEntity player, WheelTarget target) {
        ServerWorld world = player.getEntityWorld();
        return switch (target.kind()) {
            case BLOCK -> {
                if (!world.isChunkLoaded(target.pos()) || !player.canInteractWithBlockAt(target.pos(), 1.0)) {
                    yield null;
                }
                yield new WheelContext(player, world, target, world.getBlockState(target.pos()),
                    world.getBlockEntity(target.pos()), null);
            }
            case ENTITY -> {
                Entity entity = world.getEntityById(target.entityId());
                yield entity == null || !player.canInteractWithEntity(entity, 1.0) ? null
                    : new WheelContext(player, world, target, Blocks.AIR.getDefaultState(), null, entity);
            }
            case HELD -> new WheelContext(player, world, target, Blocks.AIR.getDefaultState(), null, null);
        };
    }
}

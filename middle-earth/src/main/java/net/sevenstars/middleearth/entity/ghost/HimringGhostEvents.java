package net.sevenstars.middleearth.entity.ghost;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

// What rouses the Himring ghosts besides brushing a dig spot (BrushableBlockEntityMixin): opening or breaking a
// container, or disturbing the bones of the dead
public final class HimringGhostEvents {
    private HimringGhostEvents() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world instanceof ServerWorld server && guarded(world.getBlockState(hit.getBlockPos()), world.getBlockEntity(hit.getBlockPos()))) {
                HimringGhostEntity.disturb(server, hit.getBlockPos(), player);
            }
            return ActionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world instanceof ServerWorld server && guarded(state, blockEntity)) HimringGhostEntity.disturb(server, pos, player);
        });
    }

    private static boolean guarded(BlockState state, @Nullable BlockEntity blockEntity) {
        return blockEntity instanceof Inventory || Registries.BLOCK.getId(state.getBlock()).getPath().endsWith("skeleton");
    }
}

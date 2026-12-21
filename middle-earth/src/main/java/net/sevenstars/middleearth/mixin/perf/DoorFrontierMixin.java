package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.block.WireOrientation;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A door checks redstone power up to two blocks around it on every neighbour update. At the edge of fresh terrain that
 * reads a chunk still generating and stops the server until it is done. The check is skipped until those chunks exist.
 */
@Mixin(DoorBlock.class)
public abstract class DoorFrontierMixin {
    @Inject(method = "neighborUpdate", at = @At("HEAD"), cancellable = true)
    private void middleearth$skipAtFrontier(BlockState state, World world, BlockPos pos, Block sourceBlock, @Nullable WireOrientation wireOrientation,
                                            boolean notify, CallbackInfo ci) {
        if (!(world instanceof ServerWorld serverWorld)) return;
        ServerChunkManager chunks = serverWorld.getChunkManager();
        for (int cx = (pos.getX() - 2) >> 4; cx <= (pos.getX() + 2) >> 4; cx++) {
            for (int cz = (pos.getZ() - 2) >> 4; cz <= (pos.getZ() + 2) >> 4; cz++) {
                if (chunks.getWorldChunk(cx, cz) == null) {
                    ci.cancel();
                    return;
                }
            }
        }
    }
}

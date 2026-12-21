package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla ticks a chunk's block entities once the chunk is meant to tick, even while its neighbours are still
 * generating. A block entity at the edge that reads a neighbour (comparator updates on markDirty, for one) then stops
 * the server until that neighbour is generated, which took ~2 s behind 50 exploring players. Here they wait until the
 * chunk's neighbours are done, the same rule vanilla uses for scheduled block ticks.
 */
@Mixin(WorldChunk.class)
public abstract class BlockEntityNeighboursReadyMixin {
    @Shadow @Final World world;

    @Inject(method = "canTickBlockEntity", at = @At("RETURN"), cancellable = true)
    private void middleearth$neighboursReady(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && world instanceof ServerWorld serverWorld
                && !serverWorld.getChunkManager().isTickingFutureReady(ChunkPos.toLong(pos))) {
            cir.setReturnValue(false);
        }
    }
}

package net.sevenstars.middleearth.mixin.carving;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.features.carving.CarvingStore;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// a carving goes with its block: mined, blown up, pushed or replaced
@Mixin(WorldChunk.class)
public abstract class WorldChunkCarvingMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void middleearth$dropCarvings(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<BlockState> cir) {
        BlockState old = cir.getReturnValue();
        WorldChunk chunk = (WorldChunk) (Object) this;
        if (old != null && !old.isOf(state.getBlock()) && !chunk.getWorld().isClient()) {
            CarvingStore.removeAll(chunk, pos);
        }
    }
}

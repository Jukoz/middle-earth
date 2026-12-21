package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.ChunkSection;
import net.sevenstars.middleearth.perf.RandomTickables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps a section's random-tick map (RandomTickables) in step with block changes. */
@Mixin(ChunkSection.class)
public abstract class ChunkSectionTickablesMixin implements RandomTickables.Holder {
    @Unique private long[] middleearth$tickables;
    @Unique private int middleearth$tickableCount;

    @Override
    public long[] middleearth$tickables() {
        return middleearth$tickables;
    }

    @Override
    public void middleearth$setTickables(long[] bits) {
        middleearth$tickables = bits;
    }

    @Override
    public int middleearth$tickableCount() {
        return middleearth$tickableCount;
    }

    @Override
    public void middleearth$setTickableCount(int count) {
        middleearth$tickableCount = count;
    }

    @Inject(method = "setBlockState(IIILnet/minecraft/block/BlockState;Z)Lnet/minecraft/block/BlockState;", at = @At("RETURN"))
    private void middleearth$trackTickable(int x, int y, int z, BlockState state, boolean lock, CallbackInfoReturnable<BlockState> cir) {
        RandomTickables.update((ChunkSection) (Object) this, x, y, z, cir.getReturnValue(), state);
    }

    // a recount means the blocks were replaced wholesale (loading, packets); rebuild on next use
    @Inject(method = "calculateCounts", at = @At("TAIL"))
    private void middleearth$dropTickables(CallbackInfo ci) {
        middleearth$tickables = null;
    }
}

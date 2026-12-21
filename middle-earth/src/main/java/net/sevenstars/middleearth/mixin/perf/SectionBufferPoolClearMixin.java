package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.chunk.ChunkBuilder;
import net.sevenstars.middleearth.client.render.SectionBufferPool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Leaving the world frees the pooled section buffers
@Mixin(ChunkBuilder.class)
public abstract class SectionBufferPoolClearMixin {
    @Inject(method = "stop", at = @At("TAIL"))
    private void middleearth$freePool(CallbackInfo ci) {
        SectionBufferPool.clear();
    }
}

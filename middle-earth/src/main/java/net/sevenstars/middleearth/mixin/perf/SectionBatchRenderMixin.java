package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.render.BlockRenderLayerGroup;
import net.minecraft.client.render.SectionRenderState;
import net.sevenstars.middleearth.client.render.SectionDraws;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// batched terrain draws: the opaque group draws vanilla's left-over sections and the batched regions in one pass
@Mixin(SectionRenderState.class)
public abstract class SectionBatchRenderMixin {
    @Inject(method = "renderSection", at = @At("HEAD"), cancellable = true, require = 1)
    private void middleearth$batched(BlockRenderLayerGroup group, GpuSampler sampler, CallbackInfo ci) {
        if (SectionDraws.renderOpaque((SectionRenderState) (Object) this, group, sampler)) ci.cancel();
    }
}

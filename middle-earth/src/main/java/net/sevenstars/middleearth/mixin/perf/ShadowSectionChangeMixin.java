package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.chunk.AbstractChunkRenderData;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.sevenstars.middleearth.client.shadows.MeShadowMaps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A section got new geometry: the shadow maps covering it redraw
@Mixin(ChunkBuilder.BuiltChunk.class)
public abstract class ShadowSectionChangeMixin {
    @Inject(method = "setCurrentRenderData", at = @At("TAIL"))
    private void middleearth$shadowSectionChanged(AbstractChunkRenderData data, CallbackInfo ci) {
        MeShadowMaps.sectionChanged(((ChunkBuilder.BuiltChunk) (Object) this).getSectionPos());
    }
}

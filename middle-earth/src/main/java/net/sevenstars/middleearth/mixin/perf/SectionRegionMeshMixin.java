package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.chunk.ChunkRendererRegion;
import net.minecraft.client.render.chunk.SectionBuilder;
import net.minecraft.client.render.chunk.BlockBufferAllocatorStorage;
import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.util.math.ChunkSectionPos;
import net.sevenstars.middleearth.client.render.SectionRegionMesh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// batched terrain draws: a built section's opaque meshes are sorted into facing groups and made region-relative
@Mixin(SectionBuilder.class)
public abstract class SectionRegionMeshMixin {
    @Inject(method = "build", at = @At("RETURN"), require = 1)
    private void middleearth$regionMesh(ChunkSectionPos sectionPos, ChunkRendererRegion renderRegion, VertexSorter vertexSorter,
                                        BlockBufferAllocatorStorage allocatorStorage, CallbackInfoReturnable<SectionBuilder.RenderData> cir) {
        SectionRegionMesh.finish(cir.getReturnValue(), sectionPos);
    }
}

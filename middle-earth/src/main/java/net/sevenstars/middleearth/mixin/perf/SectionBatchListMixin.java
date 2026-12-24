package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.chunk.AbstractChunkRenderData;
import net.minecraft.client.render.chunk.Buffers;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.sevenstars.middleearth.client.render.SectionDraws;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Batched terrain draws: region-relative opaque meshes go to SectionDraws instead of vanilla's per-section draw list,
// which then neither makes a draw nor writes a uniform for them
@Mixin(WorldRenderer.class)
public abstract class SectionBatchListMixin {
    @Inject(method = "renderBlockLayers", at = @At("HEAD"), require = 1)
    private void middleearth$beginBatch(Matrix4fc matrix, double cameraX, double cameraY, double cameraZ, CallbackInfoReturnable<?> cir) {
        SectionDraws.beginFrame(matrix, cameraX, cameraY, cameraZ);
    }

    @WrapOperation(method = "renderBlockLayers", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/chunk/AbstractChunkRenderData;getBuffersForLayer(Lnet/minecraft/client/render/BlockRenderLayer;)Lnet/minecraft/client/render/chunk/Buffers;"))
    private Buffers middleearth$batchOpaque(AbstractChunkRenderData data, BlockRenderLayer layer, Operation<Buffers> original,
                                           @Local ChunkBuilder.BuiltChunk chunk) {
        Buffers buffers = original.call(data, layer);
        return SectionDraws.take(chunk, layer, buffers) ? null : buffers;
    }
}

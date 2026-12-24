package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.chunk.AbstractChunkRenderData;
import net.minecraft.client.render.chunk.Buffers;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.sevenstars.middleearth.client.render.HiZ;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Hi-Z occlusion: a section hidden behind terrain is left out of every layer's draw list, batched or not
@Mixin(WorldRenderer.class)
public abstract class HiZSectionMixin {
    @WrapOperation(method = "renderBlockLayers", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/chunk/AbstractChunkRenderData;getBuffersForLayer(Lnet/minecraft/client/render/BlockRenderLayer;)Lnet/minecraft/client/render/chunk/Buffers;"))
    private Buffers middleearth$hiZ(AbstractChunkRenderData data, BlockRenderLayer layer, Operation<Buffers> original,
                                    @Local ChunkBuilder.BuiltChunk chunk) {
        if (!HiZ.sectionVisible(chunk.getOrigin())) return null;
        return original.call(data, layer);
    }
}

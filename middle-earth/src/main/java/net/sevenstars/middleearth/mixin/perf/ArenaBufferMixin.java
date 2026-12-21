package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.gl.CompiledShaderPipeline;
import net.minecraft.client.gl.GlCommandEncoder;
import net.minecraft.client.gl.RenderPassImpl;
import net.sevenstars.middleearth.client.render.ArenaEncoderMarker;
import net.sevenstars.middleearth.client.render.ArenaSlice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Section arenas: a slice shares its arena's GL buffer, so each draw from it starts at the slice's
// first vertex (base vertex) and each write or copy lands at its offset. Buffers that aren't slices pass through.
@Mixin(GlCommandEncoder.class)
public abstract class ArenaBufferMixin implements ArenaEncoderMarker {
    @ModifyVariable(method = "drawObjectWithRenderPass", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private int middleearth$sliceBaseVertex(int baseVertex, @Local(argsOnly = true) RenderPassImpl pass, @Local(argsOnly = true) CompiledShaderPipeline pipeline) {
        GpuBuffer bound = ((RenderPassVertexBuffersAccessor) pass).middleearth$vertexBuffers()[0];
        if (bound instanceof ArenaSlice slice) return baseVertex + (int) (slice.offset / pipeline.info().getVertexFormat().getVertexSize());
        return baseVertex;
    }

    @ModifyVariable(method = "writeToBuffer", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private GpuBufferSlice middleearth$writeIntoArena(GpuBufferSlice slice) {
        return toArena(slice);
    }

    @ModifyVariable(method = "mapBuffer(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;ZZ)Lcom/mojang/blaze3d/buffers/GpuBuffer$MappedView;", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private GpuBufferSlice middleearth$mapInArena(GpuBufferSlice slice) {
        return toArena(slice);
    }

    @ModifyVariable(method = "copyToBuffer", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private GpuBufferSlice middleearth$copyFromArena(GpuBufferSlice slice) {
        return toArena(slice);
    }

    @ModifyVariable(method = "copyToBuffer", at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private GpuBufferSlice middleearth$copyIntoArena(GpuBufferSlice slice) {
        return toArena(slice);
    }

    private static GpuBufferSlice toArena(GpuBufferSlice slice) {
        if (slice != null && slice.buffer() instanceof ArenaSlice arena) return new GpuBufferSlice(arena.arenaBuffer(), arena.offset + slice.offset(), slice.length());
        return slice;
    }
}

package net.sevenstars.middleearth.mixin.perf;

import com.mojang.blaze3d.buffers.GpuBuffer;
import net.minecraft.client.gl.RenderPassImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// the vertex buffer a draw is about to use, so an arena slice can add its base vertex
@Mixin(RenderPassImpl.class)
public interface RenderPassVertexBuffersAccessor {
    @Accessor("vertexBuffers")
    GpuBuffer[] middleearth$vertexBuffers();
}

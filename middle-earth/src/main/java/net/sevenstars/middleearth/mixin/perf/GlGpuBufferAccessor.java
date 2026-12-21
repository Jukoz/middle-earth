package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.gl.BufferManager;
import net.minecraft.client.gl.GlGpuBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// the GL name and buffer manager of a section arena, which its slices share
@Mixin(GlGpuBuffer.class)
public interface GlGpuBufferAccessor {
    @Accessor("id")
    int middleearth$id();

    @Accessor("bufferManager")
    BufferManager middleearth$bufferManager();
}

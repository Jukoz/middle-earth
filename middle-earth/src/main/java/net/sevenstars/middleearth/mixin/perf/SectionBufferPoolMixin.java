package net.sevenstars.middleearth.mixin.perf;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.GpuDevice;
import net.minecraft.client.render.chunk.ChunkRenderData;
import net.sevenstars.middleearth.client.render.SectionBufferPool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.nio.ByteBuffer;
import java.util.function.Supplier;

// Section vertex and index buffers come from SectionBufferPool instead of a new GPU allocation per upload
@Mixin(ChunkRenderData.class)
public abstract class SectionBufferPoolMixin {
    @Redirect(method = {"upload", "uploadIndexBuffer"}, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/GpuDevice;createBuffer(Ljava/util/function/Supplier;ILjava/nio/ByteBuffer;)Lcom/mojang/blaze3d/buffers/GpuBuffer;"))
    private GpuBuffer middleearth$pooledBuffer(GpuDevice device, Supplier<String> label, int usage, ByteBuffer data) {
        return SectionBufferPool.acquire(device, label, usage, data);
    }

    @Redirect(method = "upload", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/buffers/GpuBuffer;close()V"))
    private void middleearth$returnOutgrown(GpuBuffer buffer) {
        SectionBufferPool.release(buffer);
    }
}

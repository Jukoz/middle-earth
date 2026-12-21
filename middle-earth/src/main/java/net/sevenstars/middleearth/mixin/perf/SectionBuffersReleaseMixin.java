package net.sevenstars.middleearth.mixin.perf;

import com.mojang.blaze3d.buffers.GpuBuffer;
import net.minecraft.client.render.chunk.Buffers;
import net.sevenstars.middleearth.client.render.SectionBufferPool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// A section's buffers go back to the pool when it is cleared or unloaded
@Mixin(Buffers.class)
public abstract class SectionBuffersReleaseMixin {
    @Redirect(method = "close", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/buffers/GpuBuffer;close()V"))
    private void middleearth$returnToPool(GpuBuffer buffer) {
        SectionBufferPool.release(buffer);
    }
}

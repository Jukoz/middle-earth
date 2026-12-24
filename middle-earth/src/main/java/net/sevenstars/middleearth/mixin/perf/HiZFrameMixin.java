package net.sevenstars.middleearth.mixin.perf;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.memory.ObjectAllocator;
import net.sevenstars.middleearth.client.render.HiZ;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hi-Z occlusion: the frame's camera at the start, and the depth image taken once opaque terrain is drawn
@Mixin(WorldRenderer.class)
public abstract class HiZFrameMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void middleearth$hiZFrame(ObjectAllocator allocator, RenderTickCounter tickCounter, boolean renderBlockOutline, Camera camera,
                                      Matrix4f positionMatrix, Matrix4f basicProjectionMatrix, Matrix4f projectionMatrix,
                                      GpuBufferSlice fogBuffer, Vector4f fogColor, boolean renderSky, CallbackInfo ci) {
        HiZ.beginFrame(positionMatrix, basicProjectionMatrix);
    }

    // the main pass's first section group is the opaque one
    @Inject(method = "method_62214", require = 1, at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/render/SectionRenderState;renderSection(Lnet/minecraft/client/render/BlockRenderLayerGroup;Lnet/minecraft/client/gl/GpuSampler;)V"))
    private void middleearth$hiZCapture(CallbackInfo ci) {
        HiZ.capture();
    }
}

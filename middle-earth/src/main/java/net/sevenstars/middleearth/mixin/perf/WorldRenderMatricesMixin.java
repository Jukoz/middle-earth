package net.sevenstars.middleearth.mixin.perf;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.memory.ObjectAllocator;
import net.sevenstars.middleearth.client.clouds.MeCloudRenderer;
import net.sevenstars.middleearth.client.lod.LodRenderer;
import net.sevenstars.middleearth.client.sky.NightSky;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The frame's camera matrices, for passes that rebuild world rays from the depth buffer
@Mixin(WorldRenderer.class)
public abstract class WorldRenderMatricesMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void middleearth$captureMatrices(ObjectAllocator allocator, RenderTickCounter tickCounter, boolean renderBlockOutline, Camera camera,
                                            Matrix4f positionMatrix, Matrix4f basicProjectionMatrix, Matrix4f projectionMatrix,
                                            GpuBufferSlice fogBuffer, Vector4f fogColor, boolean renderSky, CallbackInfo ci) {
        MeCloudRenderer.captureMatrices(positionMatrix, basicProjectionMatrix); // the bobbed projection the frame is drawn with
        NightSky.captureMatrices(positionMatrix, basicProjectionMatrix);
        LodRenderer.captureMatrices(positionMatrix, basicProjectionMatrix);
        net.sevenstars.middleearth.client.shadows.MeShadows.captureMatrices(positionMatrix, basicProjectionMatrix);
    }
}

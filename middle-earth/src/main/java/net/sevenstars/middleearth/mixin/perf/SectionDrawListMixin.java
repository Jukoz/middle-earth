package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.WorldRenderer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Building the frame's section draw list copied the same view matrix and the layer enum array once per section. One
// copy of each per frame now serves every section (the uniform writer only reads them).
@Mixin(WorldRenderer.class)
public abstract class SectionDrawListMixin {
    @Unique private static final BlockRenderLayer[] MIDDLEEARTH$LAYERS = BlockRenderLayer.values();
    @Unique private Matrix4f middleearth$frameMatrix;

    @Inject(method = "renderBlockLayers", at = @At("HEAD"))
    private void middleearth$copyOnce(Matrix4fc matrix, double cameraX, double cameraY, double cameraZ, CallbackInfoReturnable<?> cir) {
        middleearth$frameMatrix = new Matrix4f(matrix);
    }

    @Redirect(method = "renderBlockLayers", at = @At(value = "NEW", target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;"))
    private Matrix4f middleearth$sharedMatrix(Matrix4fc matrix) {
        return middleearth$frameMatrix;
    }

    @Redirect(method = "renderBlockLayers", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/BlockRenderLayer;values()[Lnet/minecraft/client/render/BlockRenderLayer;"))
    private BlockRenderLayer[] middleearth$cachedLayers() {
        return MIDDLEEARTH$LAYERS;
    }
}

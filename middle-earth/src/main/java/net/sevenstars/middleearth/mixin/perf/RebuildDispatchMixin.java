package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.sevenstars.middleearth.client.render.RebuildBudget;
import net.sevenstars.middleearth.client.render.RebuildQueue;
import net.sevenstars.middleearth.client.render.SeenSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// Section rebuilds are handed out up to RebuildBudget's limit each frame instead of all at once; a section past it is
// skipped this frame before vanilla's readiness check, and keeps its rebuild flag for a later one
@Mixin(WorldRenderer.class)
public abstract class RebuildDispatchMixin {
    @Shadow private ChunkBuilder chunkBuilder;

    @Inject(method = "updateChunks", at = @At("HEAD"))
    private void middleearth$beginRebuilds(Camera camera, CallbackInfo ci) {
        if (chunkBuilder != null) RebuildBudget.beginFrame((RebuildQueue) chunkBuilder);
    }

    @WrapOperation(method = "updateChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/chunk/ChunkBuilder$BuiltChunk;needsRebuild()Z"))
    private boolean middleearth$admit(ChunkBuilder.BuiltChunk chunk, Operation<Boolean> original, @Local(argsOnly = true) Camera camera) {
        ((SeenSection) chunk).middleearth$see(RebuildBudget.frame());
        return original.call(chunk) && RebuildBudget.admit(chunk, camera);
    }

    @WrapOperation(method = "updateChunks", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean middleearth$take(List<Object> list, Object chunk, Operation<Boolean> original) {
        RebuildBudget.took();
        return original.call(list, chunk);
    }
}

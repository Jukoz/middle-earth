package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.ChunkRenderingDataPreparer;
import net.minecraft.util.thread.NameableExecutor;
import net.sevenstars.middleearth.client.render.SectionBuildPool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

// The visible-section graph rebuild runs beside the section builds instead of behind world generation
@Mixin(ChunkRenderingDataPreparer.class)
public abstract class SectionGraphPoolMixin {
    @WrapOperation(method = "updateTerrain", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Util;getMainWorkerExecutor()Lnet/minecraft/util/thread/NameableExecutor;"))
    private NameableExecutor middleearth$ownPool(Operation<NameableExecutor> original) {
        return SectionBuildPool.get();
    }
}

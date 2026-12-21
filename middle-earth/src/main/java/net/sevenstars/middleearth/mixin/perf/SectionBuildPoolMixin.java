package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.Util;
import net.minecraft.util.thread.NameableExecutor;
import net.sevenstars.middleearth.client.render.SectionBuildPool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

// Section meshes are built on their own threads, so they never queue behind world generation on the shared worker pool
@Mixin(WorldRenderer.class)
public abstract class SectionBuildPoolMixin {
    @WrapOperation(method = "reload()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Util;getMainWorkerExecutor()Lnet/minecraft/util/thread/NameableExecutor;"))
    private NameableExecutor middleearth$ownPool(Operation<NameableExecutor> original) {
        return SectionBuildPool.get();
    }
}

package net.sevenstars.middleearth.mixin.perf.settings;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.FrameGraphBuilder;
import net.sevenstars.middleearth.client.settings.PassTimer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// GPU/CPU time for every named frame-graph pass (sky, main, clouds, weather, particles, ...); wrapped, not redirected,
// so other mods' hooks on the same calls still chain
@Mixin(FrameGraphBuilder.class)
public abstract class PassTimerFrameGraphMixin {
    @WrapOperation(method = "run(Lnet/minecraft/client/util/memory/ObjectAllocator;Lnet/minecraft/client/render/FrameGraphBuilder$Profiler;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/FrameGraphBuilder$Profiler;push(Ljava/lang/String;)V"))
    private void middleearth$passBegin(FrameGraphBuilder.Profiler profiler, String name, Operation<Void> original) {
        PassTimer.begin(name);
        original.call(profiler, name);
    }

    @WrapOperation(method = "run(Lnet/minecraft/client/util/memory/ObjectAllocator;Lnet/minecraft/client/render/FrameGraphBuilder$Profiler;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/FrameGraphBuilder$Profiler;pop(Ljava/lang/String;)V"))
    private void middleearth$passEnd(FrameGraphBuilder.Profiler profiler, String name, Operation<Void> original) {
        original.call(profiler, name);
        PassTimer.end(name);
    }
}

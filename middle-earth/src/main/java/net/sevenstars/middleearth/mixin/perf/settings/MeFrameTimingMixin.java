package net.sevenstars.middleearth.mixin.perf.settings;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.sevenstars.middleearth.client.settings.FrameGovernor;
import net.sevenstars.middleearth.client.settings.GpuMemory;
import net.sevenstars.middleearth.client.settings.PassTimer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// frame times for Target FPS, first-frame hardware detect, and the whole-frame GPU/CPU span
@Mixin(MinecraftClient.class)
public abstract class MeFrameTimingMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void middleearth$frame(boolean tick, CallbackInfo ci) {
        FrameGovernor.onFrame();
        PassTimer.startFrame();
        GpuMemory.frame();
        net.sevenstars.middleearth.client.render.EntityCulling.frame();
        net.sevenstars.middleearth.client.render.NpcSprites.frame();
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;render(Lnet/minecraft/client/render/RenderTickCounter;Z)V"))
    private void middleearth$frameSpan(GameRenderer renderer, RenderTickCounter counter, boolean tick, Operation<Void> original) {
        PassTimer.begin("frame");
        original.call(renderer, counter, tick);
        PassTimer.end("frame");
    }
}

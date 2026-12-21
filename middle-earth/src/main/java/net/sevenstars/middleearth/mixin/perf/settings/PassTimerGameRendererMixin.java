package net.sevenstars.middleearth.mixin.perf.settings;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.sevenstars.middleearth.client.settings.PassTimer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

// the world as a whole, and the GUI
@Mixin(GameRenderer.class)
public abstract class PassTimerGameRendererMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;renderWorld(Lnet/minecraft/client/render/RenderTickCounter;)V"))
    private void middleearth$world(GameRenderer self, RenderTickCounter counter, Operation<Void> original) {
        PassTimer.begin("world");
        original.call(self, counter);
        PassTimer.end("world");
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V"))
    private void middleearth$gui(GuiRenderer gui, GpuBufferSlice fog, Operation<Void> original) {
        PassTimer.begin("gui");
        original.call(gui, fog);
        PassTimer.end("gui");
    }
}

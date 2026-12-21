package net.sevenstars.middleearth.mixin.perf.settings;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.render.BlockRenderLayerGroup;
import net.minecraft.client.render.SectionRenderState;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.command.RenderDispatcher;
import net.sevenstars.middleearth.client.settings.PassTimer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// splits the main pass: chunk terrain draws, and the entity / block entity command dispatch
@Mixin(WorldRenderer.class)
public abstract class PassTimerWorldMixin {
    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/SectionRenderState;renderSection(Lnet/minecraft/client/render/BlockRenderLayerGroup;Lnet/minecraft/client/gl/GpuSampler;)V"))
    private void middleearth$terrain(SectionRenderState state, BlockRenderLayerGroup group, GpuSampler sampler, Operation<Void> original) {
        PassTimer.begin("terrain");
        original.call(state, group, sampler);
        PassTimer.end("terrain");
    }

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/command/RenderDispatcher;render()V"))
    private void middleearth$entities(RenderDispatcher dispatcher, Operation<Void> original) {
        PassTimer.begin("entities");
        original.call(dispatcher);
        PassTimer.end("entities");
    }
}

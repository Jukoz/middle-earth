package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.gl.CompiledShaderPipeline;
import net.minecraft.client.gl.RenderPassImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// the pipeline a batched terrain draw runs with, for its vertex format, draw mode and uniform bindings
@Mixin(RenderPassImpl.class)
public interface RenderPassPipelineAccessor {
    @Accessor("pipeline")
    CompiledShaderPipeline middleearth$pipeline();
}

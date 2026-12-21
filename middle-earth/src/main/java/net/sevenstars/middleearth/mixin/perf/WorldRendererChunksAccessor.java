package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.BuiltChunkStorage;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// the section storage the video memory budget sweeps
@Mixin(WorldRenderer.class)
public interface WorldRendererChunksAccessor {
    @Accessor("chunks")
    BuiltChunkStorage middleearth$chunks();
}

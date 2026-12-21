package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.BuiltChunkStorage;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// Every built section within the render distance, for the sun's shadow maps (they need occluders the camera can't see)
@Mixin(WorldRenderer.class)
public interface ShadowChunkStorageAccessor {
    @Accessor("chunks")
    BuiltChunkStorage middleearth$chunks();
}

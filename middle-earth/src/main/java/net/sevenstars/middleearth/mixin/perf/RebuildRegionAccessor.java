package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.chunk.ChunkRendererRegion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

// Lets a rebuild task's block copy go when the task can no longer run: dropped from the queue, or already failed
@Mixin(targets = "net.minecraft.client.render.chunk.ChunkBuilder$BuiltChunk$RebuildTask")
public interface RebuildRegionAccessor {
    @Mutable
    @Accessor("region")
    void middleearth$setRegion(ChunkRendererRegion region);
}

package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.render.chunk.ChunkRenderTaskScheduler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

// The waiting build tasks; read and swept only while holding the scheduler's own lock
@Mixin(ChunkRenderTaskScheduler.class)
public interface RebuildSchedulerAccessor {
    @Accessor("queue")
    List<ChunkBuilder.BuiltChunk.Task> middleearth$queue();
}

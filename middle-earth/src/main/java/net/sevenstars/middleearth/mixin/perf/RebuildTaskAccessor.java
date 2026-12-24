package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.chunk.ChunkBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.concurrent.atomic.AtomicBoolean;

// A build task's flags, its section and its name, for the dispatch in RebuildQueueMixin
@Mixin(ChunkBuilder.BuiltChunk.Task.class)
public interface RebuildTaskAccessor {
    @Accessor("cancelled")
    AtomicBoolean middleearth$cancelled();

    @Accessor("finished")
    AtomicBoolean middleearth$finished();

    // the section the task builds
    @Accessor("field_53960")
    ChunkBuilder.BuiltChunk middleearth$section();

    @Invoker("getName")
    String middleearth$name();
}

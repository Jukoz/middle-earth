package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.server.world.ChunkTaskScheduler;
import net.minecraft.util.thread.TaskExecutor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkTaskScheduler.class)
public interface ChunkTaskSchedulerAccessor {
    @Accessor("executor")
    TaskExecutor<Runnable> middleearth$getExecutor();
}

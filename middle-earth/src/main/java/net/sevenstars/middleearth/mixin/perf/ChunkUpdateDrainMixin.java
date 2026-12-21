package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Deque;

// Vanilla runs a tenth of the arrived chunks' light and neighbour updates a frame, and a section can't be built until
// they have run, so new land waited on them. They now run until the Chunk update budget setting is spent (auto: a quarter
// of the Target FPS frame, 1..4 ms)
@Mixin(ClientWorld.class)
public abstract class ChunkUpdateDrainMixin {
    @Shadow @Final private Deque<Runnable> chunkUpdaters;

    @Inject(method = "runQueuedChunkUpdates", at = @At("HEAD"), cancellable = true)
    private void middleearth$drainByTime(CallbackInfo ci) {
        long end = System.nanoTime() + net.sevenstars.middleearth.client.settings.MeOptions.chunkUpdateBudgetNanos();
        int done = 0;
        Runnable next;
        while ((done < 10 || System.nanoTime() < end) && (next = chunkUpdaters.poll()) != null) {
            next.run();
            done++;
        }
        ci.cancel();
    }
}

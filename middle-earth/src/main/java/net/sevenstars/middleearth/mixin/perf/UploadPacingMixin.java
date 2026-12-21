package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.chunk.AbstractChunkRenderData;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.sevenstars.middleearth.client.render.SectionArena;
import net.sevenstars.middleearth.client.settings.MeOptions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Queue;

// Finished section meshes upload until the frame's budget is spent (half the Chunk update budget setting, doubled
// while more than 256 wait), at least 8 a frame, so a burst of them doesn't become one long frame. Replaced meshes
// are still released every frame.
@Mixin(ChunkBuilder.class)
public abstract class UploadPacingMixin {
    @Shadow @Final private Queue<Runnable> uploadQueue;
    @Shadow @Final Queue<AbstractChunkRenderData> renderQueue;

    @Inject(method = "upload", at = @At("HEAD"), cancellable = true)
    private void middleearth$pacedUpload(CallbackInfo ci) {
        long budget = MeOptions.chunkUpdateBudgetNanos() / 2;
        if (uploadQueue.size() > 256) budget *= 2;
        long end = System.nanoTime() + budget;
        int done = 0;
        Runnable next;
        while ((done < 8 || System.nanoTime() < end) && (next = uploadQueue.poll()) != null) {
            next.run();
            done++;
        }
        AbstractChunkRenderData old;
        while ((old = renderQueue.poll()) != null) old.close();
        SectionArena.tick();
        ci.cancel();
    }
}

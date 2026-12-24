package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.chunk.BlockBufferAllocatorStorage;
import net.minecraft.client.render.chunk.ChunkRendererRegion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

// A section keeps its last rebuild task until the next rebuild replaces it, and the task kept the copy of the blocks it
// was built from, so every built section held one. The copy is let go once the mesh is made (or the task turns out
// cancelled); nothing reads it after that. Never cleared from cancel(), which can land between a builder's cancelled
// check and its read of the copy.
@Mixin(targets = "net.minecraft.client.render.chunk.ChunkBuilder$BuiltChunk$RebuildTask")
public abstract class RebuildTaskReleaseMixin {
    @Shadow @Final @Mutable protected ChunkRendererRegion region;

    @Inject(method = "run", at = @At("RETURN"))
    private void middleearth$dropRegion(BlockBufferAllocatorStorage buffers, CallbackInfoReturnable<CompletableFuture<?>> cir) {
        region = null;
    }
}

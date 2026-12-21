package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.BuiltChunkStorage;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// the section at a position, for entity culling
@Mixin(BuiltChunkStorage.class)
public interface BuiltChunkStorageInvoker {
    @Invoker("getRenderedChunk")
    ChunkBuilder.BuiltChunk middleearth$chunkAt(BlockPos pos);
}

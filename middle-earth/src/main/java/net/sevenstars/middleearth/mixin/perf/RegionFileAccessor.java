package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.storage.ChunkCompressionFormat;
import net.minecraft.world.storage.RegionFile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.io.IOException;
import java.nio.ByteBuffer;

@Mixin(RegionFile.class)
public interface RegionFileAccessor {
    @Accessor("compressionFormat")
    ChunkCompressionFormat middleearth$getCompressionFormat();

    @Invoker("writeChunk")
    void middleearth$writeChunk(ChunkPos pos, ByteBuffer buf) throws IOException;
}

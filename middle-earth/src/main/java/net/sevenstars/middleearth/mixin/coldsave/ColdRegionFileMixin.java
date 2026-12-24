package net.sevenstars.middleearth.mixin.coldsave;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.storage.RegionFile;
import net.sevenstars.middleearth.perf.coldsave.ColdSaves;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;

/**
 * Region files see the region's cold pack (see ColdSaves): a chunk the file doesn't hold is read from the pack, and a
 * chunk saved or deleted here is cleared from the pack, so exactly one live copy exists.
 *
 * The packed copy is cleared only after the region file has the new one and it is on disk: a save that throws, or a
 * crash or power cut part way, leaves the packed copy in place (and while both exist, the region file's copy wins).
 */
@Mixin(RegionFile.class)
public abstract class ColdRegionFileMixin {
    @Shadow @Final private Path path;
    @Shadow @Final private FileChannel channel;

    @Inject(method = "getChunkInputStream", at = @At("RETURN"), cancellable = true)
    private void middleearth$readCold(ChunkPos pos, CallbackInfoReturnable<DataInputStream> cir) {
        if (cir.getReturnValue() != null) return;
        DataInputStream cold = ColdSaves.read(path, pos);
        if (cold != null) cir.setReturnValue(cold);
    }

    @Inject(method = "hasChunk", at = @At("RETURN"), cancellable = true)
    private void middleearth$hasCold(ChunkPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && ColdSaves.has(path.getParent(), pos)) cir.setReturnValue(true);
    }

    @Inject(method = "writeChunk", at = @At("RETURN"))
    private void middleearth$savedHot(ChunkPos pos, ByteBuffer buf, CallbackInfo ci) throws IOException {
        middleearth$supersede(pos);
    }

    @Inject(method = "delete", at = @At("RETURN"))
    private void middleearth$deletedHot(ChunkPos pos, CallbackInfo ci) throws IOException {
        middleearth$supersede(pos);
    }

    // only the first save of a packed chunk pays for the flush
    private void middleearth$supersede(ChunkPos pos) throws IOException {
        if (!ColdSaves.has(path.getParent(), pos)) return;
        channel.force(true);
        ColdSaves.forget(path, pos);
    }
}

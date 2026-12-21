package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.light.SkyLightStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A new sky light section starts as the bottom layer of the section above, repeated 16 times, and vanilla always
 * builds a full 2 KB array for it. In a 960-block world most of those layers are all sunlight or all dark, so a
 * uniform layer gives an array-free section holding that one value instead; reads are the same.
 */
@Mixin(SkyLightStorage.class)
public abstract class SkyLightStorageMixin {
    // the bottom layer is the first 256 nibbles, 128 bytes
    @Unique private static final int LAYER_BYTES = 128;

    @Inject(method = "copy(Lnet/minecraft/world/chunk/ChunkNibbleArray;)Lnet/minecraft/world/chunk/ChunkNibbleArray;", at = @At("HEAD"), cancellable = true)
    private static void middleearth$uniformLayer(ChunkNibbleArray source, CallbackInfoReturnable<ChunkNibbleArray> cir) {
        if (source.isArrayUninitialized()) return;
        byte[] bytes = source.asByteArray();
        byte first = bytes[0];
        if ((first & 15) != ((first >> 4) & 15)) return;
        for (int i = 1; i < LAYER_BYTES; i++) {
            if (bytes[i] != first) return;
        }
        cir.setReturnValue(new ChunkNibbleArray(first & 15));
    }
}

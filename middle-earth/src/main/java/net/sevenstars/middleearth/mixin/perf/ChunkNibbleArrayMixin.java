package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.world.chunk.ChunkNibbleArray;
import net.sevenstars.middleearth.perf.LightLayers;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A light section holds no array until something is written to it, and reads back its default value meanwhile.
 * Vanilla still allocates the 2 KB array when the write is that same default value (sunlight 15 into open sky),
 * which is most writes above ground. Such a write changes nothing, so it is skipped and the section stays free.
 */
@Mixin(ChunkNibbleArray.class)
public abstract class ChunkNibbleArrayMixin implements LightLayers.Compact {
    @Shadow protected byte @Nullable [] bytes;
    @Shadow private int defaultValue;

    // shared sink for skipped writes; never read
    @org.spongepowered.asm.mixin.Unique private static final byte[] MIDDLEEARTH$DISCARD = new byte[2048];

    // compact form of a published section (see LightLayers); null for ordinary sections
    @org.spongepowered.asm.mixin.Unique private byte[][] middleearth$layers;
    @org.spongepowered.asm.mixin.Unique private byte[] middleearth$layerValues;

    @Override
    public byte[][] middleearth$layers() {
        return middleearth$layers;
    }

    @Override
    public byte[] middleearth$layerValues() {
        return middleearth$layerValues;
    }

    @Override
    public void middleearth$setLayers(byte[][] layers, byte[] values) {
        middleearth$layerValues = values;
        middleearth$layers = layers;
    }

    // Light reads and writes are the hottest calls in lighting and meshing, so these hooks allocate nothing (no callback
    // objects). A default-value write into an empty section lands in a throwaway array instead of allocating one.
    @Redirect(method = "set(II)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/ChunkNibbleArray;asByteArray()[B"))
    private byte[] middleearth$skipDefaultWrite(ChunkNibbleArray self, @Local(argsOnly = true, ordinal = 1) int value) {
        if (middleearth$layers != null) {
            // first write to a copy of a layered section
            bytes = LightLayers.expand(middleearth$layers, middleearth$layerValues);
            middleearth$layers = null;
            return bytes;
        }
        if (bytes == null && (value & 15) == defaultValue) return MIDDLEEARTH$DISCARD;
        return self.asByteArray();
    }

    @ModifyExpressionValue(method = "get(I)I", at = @At(value = "FIELD", target = "Lnet/minecraft/world/chunk/ChunkNibbleArray;defaultValue:I"))
    private int middleearth$getLayered(int defaultValue, @Local(argsOnly = true) int index) {
        byte[][] layers = middleearth$layers;
        return layers != null ? LightLayers.get(layers, middleearth$layerValues, index) : defaultValue;
    }

    // A layered section has no bytes; its null check is passed so the original allocates nothing, then the result
    // becomes the expanded layers. Callers only read it (packets, saves, sky light setup).
    @ModifyExpressionValue(method = "asByteArray", at = @At(value = "FIELD", target = "Lnet/minecraft/world/chunk/ChunkNibbleArray;bytes:[B", ordinal = 0))
    private byte[] middleearth$skipAllocForLayered(byte[] bytes) {
        return bytes == null && middleearth$layers != null ? MIDDLEEARTH$DISCARD : bytes;
    }

    @ModifyReturnValue(method = "asByteArray", at = @At("RETURN"))
    private byte[] middleearth$bytesOfLayered(byte[] bytes) {
        byte[][] layers = middleearth$layers;
        return layers != null ? LightLayers.expand(layers, middleearth$layerValues) : bytes;
    }

    // layers are never written in place, so a copy shares them; a write to the copy expands it first (see set)
    @ModifyReturnValue(method = "copy", at = @At("RETURN"))
    private ChunkNibbleArray middleearth$copyLayered(ChunkNibbleArray copy) {
        byte[][] layers = middleearth$layers;
        if (layers != null) ((LightLayers.Compact) copy).middleearth$setLayers(layers, middleearth$layerValues);
        return copy;
    }

    @ModifyReturnValue(method = {"isArrayUninitialized", "isUninitialized()Z", "isUninitialized(I)Z"}, at = @At("RETURN"))
    private boolean middleearth$layeredHasData(boolean uninitialized) {
        return uninitialized && middleearth$layers == null;
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void middleearth$clearLayers(int defaultValue, CallbackInfo ci) {
        middleearth$layers = null;
    }
}

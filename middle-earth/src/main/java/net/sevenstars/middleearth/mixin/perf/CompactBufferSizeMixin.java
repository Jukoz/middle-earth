package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.util.BufferAllocator;
import net.sevenstars.middleearth.client.render.CompactTerrain;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

// a packed terrain mesh fills only the front of its allocation; the view handed to the upload is cut to match
@Mixin(BufferAllocator.CloseableBuffer.class)
public abstract class CompactBufferSizeMixin implements CompactTerrain.Resizable {
    @Shadow @Final @Mutable private int size;

    @Override
    public void middleearth$resize(int bytes) {
        if (bytes >= 0 && bytes < size) size = bytes;
    }
}

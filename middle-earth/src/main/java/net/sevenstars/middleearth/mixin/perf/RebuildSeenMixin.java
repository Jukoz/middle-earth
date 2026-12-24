package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.chunk.ChunkBuilder;
import net.sevenstars.middleearth.client.render.SeenSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// The last frame each section was in the visible list, so queued rebuilds for sections long out of view can be dropped
@Mixin(ChunkBuilder.BuiltChunk.class)
public abstract class RebuildSeenMixin implements SeenSection {
    @Unique
    private int middleearth$seen;

    @Override
    public int middleearth$seen() {
        return middleearth$seen;
    }

    @Override
    public void middleearth$see(int frame) {
        middleearth$seen = frame;
    }
}

package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ProtoChunk;
import net.minecraft.world.chunk.UpgradeData;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.WrapperProtoChunk;
import net.minecraft.world.chunk.PalettesFactory;
import net.minecraft.world.gen.chunk.BlendingData;
import net.minecraft.world.HeightLimitView;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A WrapperProtoChunk stands in for a loaded chunk and reads every section from it (getSection, getSectionArray and
// getBiomeForNoiseGen all go to the wrapped chunk), yet its constructor filled its own array with a full column of
// empty sections that nothing reads. Pointing that array at the wrapped chunk's sections lets those go.
@Mixin(WrapperProtoChunk.class)
public abstract class WrapperSectionsMixin extends ProtoChunk {
    private WrapperSectionsMixin(ChunkPos pos, UpgradeData upgradeData, HeightLimitView view, PalettesFactory palettes, BlendingData blending) {
        super(pos, upgradeData, view, palettes, blending);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void middleearth$shareSections(WorldChunk wrapped, boolean propagateToWrapped, CallbackInfo ci) {
        ChunkSection[] own = this.sectionArray;
        ChunkSection[] real = wrapped.getSectionArray();
        if (own.length == real.length) System.arraycopy(real, 0, own, 0, own.length);
    }
}

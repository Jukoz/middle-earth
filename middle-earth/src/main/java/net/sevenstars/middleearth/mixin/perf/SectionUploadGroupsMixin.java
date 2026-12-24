package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.chunk.Buffers;
import net.minecraft.client.render.chunk.ChunkRenderData;
import net.sevenstars.middleearth.client.render.MeshGroups;
import net.sevenstars.middleearth.client.render.SectionArena;
import net.sevenstars.middleearth.client.render.SectionDraws;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// batched terrain draws: an opaque mesh is placed beside its region's other meshes where it fits, and its section
// buffers learn whether what they now hold is region-relative
@Mixin(ChunkRenderData.class)
public abstract class SectionUploadGroupsMixin {
    @Shadow
    public abstract Buffers getBuffersForLayer(BlockRenderLayer layer);

    @Inject(method = "upload", at = @At("HEAD"), require = 1)
    private void middleearth$regionHint(BlockRenderLayer layer, BuiltBuffer builtBuffer, long sectionPos, CallbackInfo ci) {
        MeshGroups groups = ((MeshGroups.Holder) (Object) builtBuffer).middleearth$groups();
        SectionArena.regionHint(groups != null ? SectionDraws.regionKey(sectionPos) : SectionArena.NO_REGION);
    }

    @Inject(method = "upload", at = @At("TAIL"), require = 1)
    private void middleearth$keepGroups(BlockRenderLayer layer, BuiltBuffer builtBuffer, long sectionPos, CallbackInfo ci) {
        SectionArena.regionHint(SectionArena.NO_REGION);
        Buffers buffers = getBuffersForLayer(layer);
        if (buffers != null) ((MeshGroups.Holder) (Object) buffers).middleearth$setGroups(((MeshGroups.Holder) (Object) builtBuffer).middleearth$groups());
    }
}

package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.BuiltChunkStorage;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Crossing a section boundary re-checked every section in render distance (60 per column in our tall world). A
// column's sections always move together, so a column whose bottom section is already in place is skipped whole.
@Mixin(BuiltChunkStorage.class)
public abstract class SectionWrapSkipMixin {
    @Shadow @Final protected WorldRenderer worldRenderer;
    @Shadow @Final protected World world;
    @Shadow protected int sizeY;
    @Shadow protected int sizeX;
    @Shadow protected int sizeZ;
    @Shadow private int viewDistance;
    @Shadow private ChunkSectionPos sectionPos;
    @Shadow public ChunkBuilder.BuiltChunk[] chunks;

    @Shadow
    protected abstract int getChunkIndex(int x, int y, int z);

    @Inject(method = "updateCameraPosition", at = @At("HEAD"), cancellable = true)
    private void middleearth$moveChangedColumns(ChunkSectionPos camera, CallbackInfo ci) {
        int bottom = world.getBottomSectionCoord();
        for (int i = 0; i < sizeX; i++) {
            int minX = camera.getSectionX() - viewDistance;
            int x = minX + Math.floorMod(i - minX, sizeX);
            for (int l = 0; l < sizeZ; l++) {
                int minZ = camera.getSectionZ() - viewDistance;
                int z = minZ + Math.floorMod(l - minZ, sizeZ);
                if (chunks[getChunkIndex(i, 0, l)].getSectionPos() == ChunkSectionPos.asLong(x, bottom, z)) continue;
                for (int o = 0; o < sizeY; o++) {
                    ChunkBuilder.BuiltChunk chunk = chunks[getChunkIndex(i, o, l)];
                    long target = ChunkSectionPos.asLong(x, bottom + o, z);
                    if (chunk.getSectionPos() != target) chunk.setSectionPos(target);
                }
            }
        }
        sectionPos = camera;
        worldRenderer.getChunkRenderingDataPreparer().scheduleTerrainUpdate();
        ci.cancel();
    }
}

package net.sevenstars.middleearth.mixin.world;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.MiddleEarth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * Cave decoration (moss, vines, dripleaf pools, stone blobs) runs after structure pieces and grew into the
 * Erebor halls, holds and deeps. Worldgen features rooted underground near a piece of a no_geodes structure are skipped.
 */
@Mixin(ConfiguredFeature.class)
public class HoldDecorationMixin {
    private static final TagKey<Structure> NO_GEODES = TagKey.of(RegistryKeys.STRUCTURE, Identifier.of(MiddleEarth.MOD_ID, "no_geodes"));
    // a moss patch spreads about 7 blocks from its root
    private static final int MARGIN = 8;

    @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    private void me$noCaveGrowthInHolds(StructureWorldAccess world, ChunkGenerator generator, Random random, BlockPos origin, CallbackInfoReturnable<Boolean> cir) {
        if (world instanceof ChunkRegion && underground(world, origin) && nearHoldPiece(world, origin))
            cir.setReturnValue(false);
    }

    // the gates stand on the surface, where grass and trees still belong
    private static boolean underground(StructureWorldAccess world, BlockPos origin) {
        return origin.getY() < world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, origin.getX(), origin.getZ()) - 4;
    }

    // Structure references cover every chunk a start reaches, so the origin's chunk and the chunks MARGIN away are enough
    private static boolean nearHoldPiece(StructureWorldAccess world, BlockPos origin) {
        Registry<Structure> structures = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        int lastX = Integer.MIN_VALUE, lastZ = Integer.MIN_VALUE;
        for (int dx = -MARGIN; dx <= MARGIN; dx += MARGIN) {
            for (int dz = -MARGIN; dz <= MARGIN; dz += MARGIN) {
                ChunkPos at = new ChunkPos(origin.add(dx, 0, dz));
                if ((at.x == lastX && at.z == lastZ) || !world.isChunkLoaded(at.x, at.z))
                    continue;
                lastX = at.x;
                lastZ = at.z;
                for (Map.Entry<Structure, LongSet> entry : world.getChunk(at.x, at.z).getStructureReferences().entrySet()) {
                    if (entry.getValue().isEmpty() || !structures.getEntry(entry.getKey()).isIn(NO_GEODES))
                        continue;
                    for (long startChunk : entry.getValue()) {
                        ChunkPos startPos = new ChunkPos(startChunk);
                        // a start further than the region reaches would throw
                        if (!world.isChunkLoaded(startPos.x, startPos.z))
                            continue;
                        StructureStart start = world.getChunk(startPos.x, startPos.z, ChunkStatus.STRUCTURE_STARTS).getStructureStart(entry.getKey());
                        if (start == null || !start.hasChildren())
                            continue;
                        for (StructurePiece piece : start.getChildren()) {
                            if (piece.getBoundingBox().expand(MARGIN).contains(origin))
                                return true;
                        }
                    }
                }
            }
        }
        return false;
    }
}

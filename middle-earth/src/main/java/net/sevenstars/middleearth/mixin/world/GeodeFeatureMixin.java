package net.sevenstars.middleearth.mixin.world;

import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.GeodeFeature;
import net.minecraft.world.gen.feature.GeodeFeatureConfig;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.MiddleEarth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No geode grows where a structure tagged no_geodes (the Erebor halls, holds and deeps) will stand. */
@Mixin(GeodeFeature.class)
public class GeodeFeatureMixin {
    private static final TagKey<Structure> NO_GEODES = TagKey.of(RegistryKeys.STRUCTURE, Identifier.of(MiddleEarth.MOD_ID, "no_geodes"));

    @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    private void me$noGeodesInHolds(FeatureContext<GeodeFeatureConfig> context, CallbackInfoReturnable<Boolean> cir) {
        if (insideTagged(context.getWorld(), new ChunkPos(context.getOrigin())))
            cir.setReturnValue(false);
    }

    // Structure references are set before features, and a geode reaches at most into the next chunk
    private static boolean insideTagged(StructureWorldAccess world, ChunkPos center) {
        Registry<Structure> structures = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!world.isChunkLoaded(center.x + dx, center.z + dz))
                    continue;
                for (var entry : world.getChunk(center.x + dx, center.z + dz).getStructureReferences().entrySet()) {
                    if (!entry.getValue().isEmpty() && structures.getEntry(entry.getKey()).isIn(NO_GEODES))
                        return true;
                }
            }
        }
        return false;
    }
}

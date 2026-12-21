package net.sevenstars.middleearth.mixin.world;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ProtoChunk;
import net.minecraft.world.chunk.SerializedChunk;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.storage.StorageKey;
import net.sevenstars.middleearth.features.generation.chunkgen.StructureShield;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// starts read from disk go into the shield's index as well
@Mixin(SerializedChunk.class)
public class StructureShieldLoadMixin {
    @Inject(method = "convert", at = @At("RETURN"))
    private void middleearth$indexStarts(ServerWorld world, PointOfInterestStorage poi, StorageKey key, ChunkPos pos, CallbackInfoReturnable<ProtoChunk> cir) {
        StructureShield.index(world.getRegistryKey(), cir.getReturnValue());
    }
}

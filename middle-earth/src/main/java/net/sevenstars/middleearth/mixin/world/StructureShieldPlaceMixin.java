package net.sevenstars.middleearth.mixin.world;

import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.StructureShield;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A structure placed in an early step (the misty dwarf mine, the mordor ruin) must still write into its own pieces
@Mixin(StructureStart.class)
public class StructureShieldPlaceMixin {
    @Inject(method = "place", at = @At("HEAD"))
    private void me$beginPlacing(StructureWorldAccess world, StructureAccessor accessor, ChunkGenerator generator, Random random, BlockBox chunkBox, ChunkPos chunkPos, CallbackInfo ci) {
        StructureShield.beginPlacing();
    }

    @Inject(method = "place", at = @At("RETURN"))
    private void me$endPlacing(StructureWorldAccess world, StructureAccessor accessor, ChunkGenerator generator, Random random, BlockBox chunkBox, ChunkPos chunkPos, CallbackInfo ci) {
        StructureShield.endPlacing();
    }
}

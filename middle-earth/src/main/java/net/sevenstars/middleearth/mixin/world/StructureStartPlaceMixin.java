package net.sevenstars.middleearth.mixin.world;

import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.features.world.settlement.Settlements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// World Update settlement records, made when a settlement's structure is placed (world generation or /place)
@Mixin(StructureStart.class)
public class StructureStartPlaceMixin {
    @Inject(method = "place", at = @At("HEAD"))
    private void me$worldSettlement(StructureWorldAccess world, StructureAccessor accessor, ChunkGenerator generator, Random random, BlockBox chunkBox, ChunkPos chunkPos, CallbackInfo ci) {
        StructureStart start = (StructureStart) (Object) this;
        if (start.hasChildren())
            Settlements.onStructurePlaced(world, start);
    }
}

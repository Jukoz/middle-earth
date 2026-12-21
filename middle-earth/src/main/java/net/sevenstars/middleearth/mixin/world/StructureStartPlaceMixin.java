package net.sevenstars.middleearth.mixin.world;

import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.features.world.settlement.Settlements;
import net.sevenstars.middleearth.features.world.structure.KnockThrough;
import net.sevenstars.middleearth.features.world.structure.RegionalStone;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// World Update settlement records, made when a settlement's structure is placed (world generation or /place), the structure's region for RegionalStone, and walled-off corridors knocked through
@Mixin(StructureStart.class)
public class StructureStartPlaceMixin {
    @Inject(method = "place", at = @At("HEAD"))
    private void me$worldSettlement(StructureWorldAccess world, StructureAccessor accessor, ChunkGenerator generator, Random random, BlockBox chunkBox, ChunkPos chunkPos, CallbackInfo ci) {
        StructureStart start = (StructureStart) (Object) this;
        if (start.hasChildren()) {
            Settlements.onStructurePlaced(world, start);
            RegionalStone.beginPlacing(world, generator, start);
        }
    }

    @Inject(method = "place", at = @At("RETURN"))
    private void me$endRegionalStone(StructureWorldAccess world, StructureAccessor accessor, ChunkGenerator generator, Random random, BlockBox chunkBox, ChunkPos chunkPos, CallbackInfo ci) {
        StructureStart start = (StructureStart) (Object) this;
        if (start.hasChildren())
            KnockThrough.apply(world, start, chunkBox);
        RegionalStone.endPlacing();
    }
}

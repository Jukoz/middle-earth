package net.sevenstars.middleearth.world.chunkgen;

import net.minecraft.util.math.BlockBox;

import java.util.List;

// On ChunkRegion, which is made anew for each chunk it decorates
public interface ShieldedRegion {
    void middleEarth$setPieces(List<StructureShield.Piece> pieces);

    List<StructureShield.Piece> middleEarth$getPieces();

    // the boxes the running feature can't write in
    void middleEarth$setShielded(List<BlockBox> boxes);
}

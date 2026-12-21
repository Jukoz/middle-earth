package net.sevenstars.middleearth.features.generation.chunkgen;

import net.minecraft.util.math.BlockBox;
import org.jetbrains.annotations.Nullable;

/**
 * A code-built structure piece that wants the ground under it levelled: the terrain inside the box's x/z is set so its
 * top block is at the box's min y, and the land around blends back to its own height over the adapt margin.
 * The piece's bounding box has to reach over that margin, so the chunks around it hold a reference to it.
 */
public interface FittedPiece {
    @Nullable BlockBox terrainFit();
}

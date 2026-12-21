package net.sevenstars.middleearth.features.generation.chunkgen;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.sevenstars.middleearth.block.registration.StoneGravelsME;
import net.sevenstars.middleearth.features.generation.biomes.BlocksLayeringData;

/**
 * Which gravel lies at a column: the gravel of the bedrock layer under it, else vanilla gravel. The generator, the
 * gravel patches and the far terrain all ask here, so a gravel stretch is one gravel and looks the same from afar.
 */
public final class LocalGravel {

    // banded and volcanic rock alternate every few blocks: their gravel is the main rock's so it doesn't stripe
    public static Block from(Geology.Column rock, int rockTop, BlocksLayeringData layering) {
        Geology.Style style = Geology.style(layering);
        Block bed = style == Geology.Style.VOLCANIC ? Blocks.BASALT : rock.bedAt(rockTop).getBlock();
        if (style == Geology.Style.BANDED && layering.layers.size() >= 2 && bed == layering.layers.get(1).block) {
            bed = layering.layers.getFirst().block;
        }
        Block gravel = StoneGravelsME.gravelFor(bed);
        return gravel != null ? gravel : Blocks.GRAVEL;
    }

    /** The same answer without a generated column; height is the height map's, as the generator gets it. */
    public static Block at(int x, int z, long seed, BlocksLayeringData layering, float height) {
        int bottom = MiddleEarthChunkGenerator.DEEPSLATE_LEVEL + (int) MiddleEarthChunkGenerator.caveBlendNoise(x, z, seed);
        int rockTop = rockTop(bottom, height);
        return from(Geology.column(x, z, seed, layering, bottom, rockTop), rockTop, layering);
    }

    // as fillColumns lays the layers: up to one under the soil
    static int rockTop(int bottom, float height) {
        float dirtHeight = MiddleEarthChunkGenerator.HEIGHT + height - 1;
        return bottom + (int) (dirtHeight - bottom) + 1;
    }

    private LocalGravel() {
    }
}

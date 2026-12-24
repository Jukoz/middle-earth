package net.sevenstars.middleearth.features.generation.ruins;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePiecesCollector;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;

import java.util.List;
import java.util.Optional;

// One fixed site: the fortress stands on the crown of Himling and nowhere else. The structure set offers every chunk,
// and only the site's chunk answers. The court floor is set so even the outer courtyard stands above every rise out to
// the outer wall; the ground piece raises the hill to it, then HimringAssembler lays the jigsaw templates (walls, outbuildings, three levels below)
public final class HimringFortressStructure extends Structure {
    public static final MapCodec<HimringFortressStructure> CODEC = createCodec(HimringFortressStructure::new);

    static final int SITE_X = IslandRuinStructure.scaled(11136);
    static final int SITE_Z = IslandRuinStructure.scaled(17680);
    private static final int SAMPLE_RADIUS = HimringFortressPiece.OUTER_WALL;
    private static final int SAMPLE_STEP = 4;
    private static final int RAISE = 2;

    public HimringFortressStructure(Config config) {
        super(config);
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos site = new ChunkPos(new BlockPos(SITE_X, 0, SITE_Z));
        if (!context.chunkPos().equals(site)) return Optional.empty();
        int floor = floorAt(SITE_X, SITE_Z);
        BlockPos center = new BlockPos(SITE_X, floor, SITE_Z);
        Random random = Random.create(context.seed() ^ center.asLong());
        BlockRotation rotation = BlockRotation.random(random);
        List<StructurePiece> pieces = HimringAssembler.assemble(context, random, center, rotation);
        if (pieces.isEmpty()) return Optional.empty();
        StructurePiecesCollector collector = new StructurePiecesCollector();
        collector.addPiece(new HimringFortressPiece(center, floor, rotation, floor - HimringFortressPiece.TERRACE_DROP - 1 - groundRound(SITE_X, SITE_Z)));
        pieces.forEach(collector::addPiece);
        return Optional.of(new StructurePosition(center, Either.right(collector)));
    }

    private static int floorAt(int x, int z) {
        float top = Float.NEGATIVE_INFINITY;
        for (int dx = -SAMPLE_RADIUS; dx <= SAMPLE_RADIUS; dx += SAMPLE_STEP)
            for (int dz = -SAMPLE_RADIUS; dz <= SAMPLE_RADIUS; dz += SAMPLE_STEP)
                top = Math.max(top, MiddleEarthHeightMap.getHeight(x + dx, z + dz));
        return (int) (1 + RAISE + HimringFortressPiece.TERRACE_DROP + MiddleEarthChunkGenerator.DIRT_HEIGHT + top);
    }

    // the island's own ground just outside the outer wall, on average: what the hill falls back to
    private static float groundRound(int x, int z) {
        float sum = 0;
        int n = 0;
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16;
            int r = HimringFortressPiece.OUTER_WALL + 8;
            sum += MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x + (int) Math.round(r * Math.cos(a)), z + (int) Math.round(r * Math.sin(a)));
            n++;
        }
        return sum / n;
    }

    @Override
    public StructureType<?> getType() {
        return Ruins.HIMRING_FORTRESS;
    }
}

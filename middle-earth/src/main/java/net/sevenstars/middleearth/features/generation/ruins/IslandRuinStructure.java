package net.sevenstars.middleearth.features.generation.ruins;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;

import java.util.Arrays;
import java.util.Optional;

// The smaller First Age island ruins and the Second Age ruins of Eregion, one structure type for all of them: the kind
// names the builder in IslandRuinPiece. A kind with a site stands there alone (the structure set offers every chunk),
// the others go where their structure set's spread puts them, island kinds only inside the island region, so the open
// sea elsewhere stays empty.
public final class IslandRuinStructure extends Structure {
    public static final MapCodec<IslandRuinStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            configCodecBuilder(instance),
            Codec.STRING.fieldOf("kind").forGetter(s -> s.kind),
            Codec.INT.optionalFieldOf("site_x").forGetter(s -> s.siteX),
            Codec.INT.optionalFieldOf("site_z").forGetter(s -> s.siteZ)
    ).apply(instance, IslandRuinStructure::new));

    // the Beleriand islands, Tol Morwen to Himling; coordinates here and in the site_x/site_z of the data are authored on
    // the iteration-3 map and scaled to the running one
    static final double MAP_SCALE = Math.pow(2, MiddleEarthMapConfigs.MAP_ITERATION - 3);
    private static final int REGION_MIN_X = scaled(800), REGION_MAX_X = scaled(12400), REGION_MIN_Z = scaled(15000), REGION_MAX_Z = scaled(19900);

    static int scaled(int authored) {
        return (int) Math.round(authored * MAP_SCALE);
    }

    private final String kind;
    private final Optional<Integer> siteX;
    private final Optional<Integer> siteZ;

    private IslandRuinStructure(Config config, String kind, Optional<Integer> siteX, Optional<Integer> siteZ) {
        super(config);
        this.kind = kind;
        this.siteX = siteX;
        this.siteZ = siteZ;
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunk = context.chunkPos();
        int x, z;
        if (siteX.isPresent() && siteZ.isPresent()) {
            x = scaled(siteX.get());
            z = scaled(siteZ.get());
            if (!chunk.equals(new ChunkPos(new BlockPos(x, 0, z)))) return Optional.empty();
        } else {
            x = chunk.getStartX() + context.random().nextInt(16);
            z = chunk.getStartZ() + context.random().nextInt(16);
            boolean island = !kind.startsWith("eregion");
            if (island && (x < REGION_MIN_X || x > REGION_MAX_X || z < REGION_MIN_Z || z > REGION_MAX_Z)) return Optional.empty();
        }
        int turn = context.random().nextInt(4);
        int floor = floorFor(kind, x, z, turn);
        BlockPos center = new BlockPos(x, floor, z);
        return Optional.of(new StructurePosition(center, collector -> collector.addPiece(new IslandRuinPiece(kind, center, turn))));
    }

    // a levelled ruin sits at the median ground of its pad, so it cuts and fills about as much; others on the spot's ground
    private static int floorFor(String kind, int x, int z, int turn) {
        int[] f = IslandRuinPiece.footprint(kind);
        if (f == null) return RuinKit.terrainTop(x, z) + 1;
        int[] heights = new int[64];
        int n = 0;
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                int ax = f[0] + (f[1] - f[0]) * i / 7, az = f[2] + (f[3] - f[2]) * j / 7;
                int dx = switch (turn & 3) { case 1 -> az; case 2 -> -ax; case 3 -> -az; default -> ax; };
                int dz = switch (turn & 3) { case 1 -> -ax; case 2 -> -az; case 3 -> ax; default -> az; };
                heights[n++] = RuinKit.terrainTop(x + dx, z + dz);
            }
        }
        Arrays.sort(heights, 0, n);
        return heights[n / 2] + 1;
    }

    @Override
    public StructureType<?> getType() {
        return Ruins.ISLAND_RUIN;
    }
}

package net.sevenstars.middleearth.features.entjars;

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

// An Ent-house of Fangorn: a bay in the ground walled at the back, a spring falling into a basin there, a great stone
// table, boughs over the back half and Ent-jars in shade and in the open. Wellinghall is the great one, at a fixed site
// in the western reach toward Methedras (authored on the iteration-3 map and scaled to the running one); the lesser
// houses go where their structure set's spread puts them, the biome tag keeping them in Fangorn.
public final class EntHouseStructure extends Structure {
    public static final MapCodec<EntHouseStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            configCodecBuilder(instance),
            Codec.BOOL.optionalFieldOf("great", false).forGetter(s -> s.great),
            Codec.INT.optionalFieldOf("site_x").forGetter(s -> s.siteX),
            Codec.INT.optionalFieldOf("site_z").forGetter(s -> s.siteZ)
    ).apply(instance, EntHouseStructure::new));

    private static final double MAP_SCALE = Math.pow(2, MiddleEarthMapConfigs.MAP_ITERATION - 3);

    private final boolean great;
    private final Optional<Integer> siteX;
    private final Optional<Integer> siteZ;

    private EntHouseStructure(Config config, boolean great, Optional<Integer> siteX, Optional<Integer> siteZ) {
        super(config);
        this.great = great;
        this.siteX = siteX;
        this.siteZ = siteZ;
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunk = context.chunkPos();
        int x, z;
        if (siteX.isPresent() && siteZ.isPresent()) {
            x = (int) Math.round(siteX.get() * MAP_SCALE);
            z = (int) Math.round(siteZ.get() * MAP_SCALE);
            if (!chunk.equals(new ChunkPos(new BlockPos(x, 0, z)))) return Optional.empty();
        } else {
            x = chunk.getStartX() + context.random().nextInt(16);
            z = chunk.getStartZ() + context.random().nextInt(16);
        }
        int turn = context.random().nextInt(4);
        int floor = medianGround(x, z, EntHousePiece.radius(great));
        BlockPos center = new BlockPos(x, floor, z);
        return Optional.of(new StructurePosition(center, collector -> collector.addPiece(new EntHousePiece(center, turn, great))));
    }

    // the floor sits at the median ground of the bay, so it cuts into the rise about as much as it fills
    private static int medianGround(int x, int z, int r) {
        int[] heights = new int[81];
        int n = 0;
        for (int i = -4; i <= 4; i++)
            for (int j = -4; j <= 4; j++)
                heights[n++] = EntHousePiece.terrainTop(x + i * r / 4, z + j * r / 4);
        Arrays.sort(heights, 0, n);
        return heights[n / 2] + 1;
    }

    @Override
    public StructureType<?> getType() {
        return EntJars.ENT_HOUSE;
    }
}

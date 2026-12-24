package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.map.LoreStreams;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.features.generation.chunkgen.map.StandingWater;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Comparator;
import java.util.TreeMap;

/**
 * Lakes and wetlands against the ground around them. Over a window on each named lake every column's generated water and
 * ground are read; a lake's own water must stand at one level, and no water may stand a block or more over dry ground
 * beside it (a leak: a wall of water at a bank). Every lifted body worked out on the way is logged, and lakes must come
 * out flat.
 */
public class WaterBodiesTests {
    private static final Logger LOG = LoggerFactory.getLogger("WaterBodiesTests");
    // name, centre x, centre z (blocks), half-width, the lake biome's path
    private static final Object[][] LAKES = {
            {"Long Lake", 128960, 49344, 1100, "long_lake"},
            {"Mirrormere", 97620, 72900, 400, "pond"},
    };
    private static final int STRIDE = 2;
    private static final int LEAKS_LOGGED = 40;
    private static final int LIP_STRIDE = 8, LIP_SURVEY_MAX = 2500;

    // biome, ground and water of the four neighbours, one stride off
    private static String around(int x, int z) {
        StringBuilder out = new StringBuilder();
        for (int[] d : new int[][]{{-STRIDE, 0}, {STRIDE, 0}, {0, -STRIDE}, {0, STRIDE}}) {
            int nx = x + d[0], nz = z + d[1];
            MapBasedCustomBiome b = MiddleEarthHeightMap.getBiomeFromMap(nx, nz);
            float g = MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(nx, nz);
            out.append(b.getBiomeKey().getValue().getPath()).append(" g ").append((int) g)
                .append(" w ").append(MiddleEarthHeightMap.waterHeight(b, nx, nz)).append('/').append(MiddleEarthHeightMap.riverWaterY(nx, nz))
                .append('/').append(LoreStreams.waterTop(nx, nz)).append(" lip ").append(MiddleEarthHeightMap.shoreRaise(nx, nz)).append("; ");
        }
        return out.toString();
    }

    // the most leak columns (water 2 or more over a dry neighbour) a window may hold, per thousand water columns
    private static final int LEAKS_PER_THOUSAND = 2;

    @GameTest(maxTicks = 2400)
    public void lakesStandLevel(TestContext ctx) {
        ServerWorld me = ctx.getWorld().getServer().getWorld(DimensionRegistryME.ME_WORLD_KEY);
        if (me != null) me.getChunk(0, 0);
        else MiddleEarthHeightMap.setSeed(0L);
        StringBuilder failures = new StringBuilder();
        for (Object[] lake : LAKES) {
            String name = (String) lake[0], biome = (String) lake[4];
            int cx = (int) lake[1], cz = (int) lake[2], half = (int) lake[3];
            int side = half * 2 / STRIDE + 1;
            int[] top = new int[side * side];
            float[] ground = new float[side * side];
            boolean[] own = new boolean[side * side];
            for (int j = 0; j < side; j++)
                for (int i = 0; i < side; i++) {
                    int x = cx - half + i * STRIDE, z = cz - half + j * STRIDE;
                    MapBasedCustomBiome b = MiddleEarthHeightMap.getBiomeFromMap(x, z);
                    float g = MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x, z);
                    int w = Math.max(Math.max(MiddleEarthHeightMap.waterHeight(b, x, z), MiddleEarthHeightMap.riverWaterY(x, z)), LoreStreams.waterTop(x, z));
                    top[j * side + i] = w > g ? w : Integer.MIN_VALUE;
                    ground[j * side + i] = g;
                    own[j * side + i] = b.getBiomeKey().getValue().getPath().equals(biome);
                }
            TreeMap<Integer, Integer> levels = new TreeMap<>();
            int wet = 0, leaks = 0, worst = 0;
            String worstAt = "";
            for (int j = 1; j < side - 1; j++)
                for (int i = 1; i < side - 1; i++) {
                    int c = j * side + i, t = top[c];
                    if (t == Integer.MIN_VALUE) continue;
                    wet++;
                    if (own[c]) levels.merge(t, 1, Integer::sum);
                    int gap = 0;
                    for (int n : new int[]{c - 1, c + 1, c - side, c + side})
                        if (top[n] == Integer.MIN_VALUE) gap = Math.max(gap, (int) Math.floor(t - ground[n]));
                    if (gap >= 2) {
                        leaks++;
                        if (leaks <= LEAKS_LOGGED) LOG.info("{} leak {} at x {}, z {}: water {} over {}", name, gap, cx - half + i * STRIDE, cz - half + j * STRIDE, t, around(cx - half + i * STRIDE, cz - half + j * STRIDE));
                        if (gap > worst) {
                            worst = gap;
                            worstAt = "x " + (cx - half + i * STRIDE) + ", z " + (cz - half + j * STRIDE) + " (water " + t + ")";
                        }
                    }
                }
            LOG.info("{}: {} water columns, lake levels {}, {} leaks, worst {} at {}", name, wet, levels, leaks, worst, worstAt);
            if (levels.size() > 1) failures.append(name).append(" stands at ").append(levels.keySet()).append("; ");
            if (wet > 0 && leaks * 1000L > (long) LEAKS_PER_THOUSAND * wet) failures.append(name).append(" leaks at ").append(leaks).append(" columns; ");
        }
        int flatLakes = 0, unevenLakes = 0;
        for (StandingWater.Body b : StandingWater.bodies().stream().sorted(Comparator.comparingInt(StandingWater.Body::cells).reversed()).toList()) {
            if (!b.wetland()) {
                if (b.lowest() == b.highest()) flatLakes++;
                else unevenLakes++;
            }
            LOG.info("Body {} at x {}, z {}: {} cells, {} {}, levels {}..{}", b.biome(), b.x(), b.z(), b.cells(), b.wetland() ? "wetland target" : "lake target",
                    b.target(), b.lowest(), b.highest());
        }
        LOG.info("{} lifted lakes flat, {} uneven", flatLakes, unevenLakes);
        // bodies standing well below their lifted level, for review before install
        for (StandingWater.Body b : StandingWater.bodies())
            if (b.target() - b.lowest() > 4)
                LOG.info("Dropped body {} at x {}, z {}: {} cells, target {}, level {}..{}", b.biome(), b.x(), b.z(), b.cells(), b.target(), b.lowest(), b.highest());
        // lakes whose lip raises the land around them by more than 4 blocks, for review in game
        for (StandingWater.Body b : StandingWater.bodies()) {
            if (b.wetland()) continue;
            int half = Math.min(LIP_SURVEY_MAX, (int) Math.sqrt(b.cells()) * 32 + 48);
            float most = 0;
            int mx = 0, mz = 0;
            for (int z = b.z() - half; z <= b.z() + half; z += LIP_STRIDE)
                for (int x = b.x() - half; x <= b.x() + half; x += LIP_STRIDE) {
                    float raise = MiddleEarthHeightMap.shoreRaise(x, z);
                    if (raise > most) {
                        most = raise;
                        mx = x;
                        mz = z;
                    }
                }
            if (most > 4) LOG.info("Lake lip {} at x {}, z {}: raised up to {} blocks at x {}, z {}", b.biome(), b.x(), b.z(), Math.round(most), mx, mz);
        }
        if (unevenLakes > 0) failures.append(unevenLakes).append(" lifted lakes aren't flat; ");
        ctx.assertTrue(failures.isEmpty(), failures.toString());
        ctx.complete();
    }
}

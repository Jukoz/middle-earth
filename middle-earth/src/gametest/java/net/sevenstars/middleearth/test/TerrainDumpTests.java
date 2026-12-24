package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.map.LoreStreams;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * Saves the game's final terrain height (every runtime layer) and the map biome, for the terrain QA scripts.
 * Writes terrain_dump/<label>/: map.f32 + map.u16 for the whole world at -Dmiddleearth.dumpStride blocks, and one
 * pair per window listed in terrain_dump/windows.txt ("name mapX mapZ radiusMapPx strideBlocks", map pixels of the
 * 3000 px map, so windows survive a change of map iteration). Heights are world y of the surface; biomes index biomes.txt;
 * <name>.w16 is the generated water top there (lake, river or hand-drawn stream), Short.MIN_VALUE where none stands.
 */
public class TerrainDumpTests {
    private static final Pattern WINDOW = Pattern.compile("^\\s*(\\S+)\\s+([\\d.]+)\\s+([\\d.]+)\\s+([\\d.]+)\\s+(\\d+)\\s*$");

    @GameTest(maxTicks = 20)
    public void terrainDump(TestContext context) throws IOException {
        try {
            run(context);
        } catch (Throwable t) {
            java.io.StringWriter sw = new java.io.StringWriter();
            t.printStackTrace(new java.io.PrintWriter(sw));
            Path err = Path.of("terrain_dump").toAbsolutePath().resolve(System.getProperty("middleearth.dumpLabel", "dump")).resolve("error.txt");
            Files.createDirectories(err.getParent());
            Files.writeString(err, sw.toString());
            System.out.println("TERRAIN DUMP FAILED\n" + sw);
            throw t;
        }
    }

    private void run(TestContext context) throws IOException {
        ServerWorld me = context.getWorld().getServer().getWorld(DimensionRegistryME.ME_WORLD_KEY);
        Path root = Path.of("terrain_dump").toAbsolutePath();
        Path out = root.resolve(System.getProperty("middleearth.dumpLabel", "dump"));
        Files.createDirectories(out);
        // the test server may not load the Middle-earth dimension; the height map needs only its seed
        if (me != null) me.getChunk(0, 0);
        else MiddleEarthHeightMap.setSeed(Long.getLong("middleearth.dumpSeed", 0L));
        double blocksPerMapPx = MiddleEarthMapConfigs.FULL_MAP_SIZE / 3000.0;
        Map<String, Integer> biomeIds = new HashMap<>();
        List<String> biomeNames = new ArrayList<>();
        List<String> meta = new ArrayList<>();
        meta.add("iteration " + MiddleEarthMapConfigs.MAP_ITERATION);
        meta.add("full_map_size " + MiddleEarthMapConfigs.FULL_MAP_SIZE);
        meta.add("map_data " + MiddleEarthMapConfigs.MAP_DATA_VERSION);
        meta.add("seed " + MiddleEarthHeightMap.getSeed());
        for (String key : List.of("middleearth.terrain", "middleearth.ridges", "middleearth.peakCones", "middleearth.mapData"))
            meta.add("property " + key + " " + System.getProperty(key));

        int stride = Integer.getInteger("middleearth.dumpStride", 32);
        if (stride > 0) {
            long t0 = System.nanoTime();
            int n = MiddleEarthMapConfigs.FULL_MAP_SIZE / stride;
            dump(out, "map", 0, 0, n, n, stride, biomeIds, biomeNames);
            meta.add(String.format("window map 0 0 %d %d %d %.0fs", n, n, stride, (System.nanoTime() - t0) / 1e9));
        }
        Path windows = root.resolve("windows.txt");
        if (Files.exists(windows)) {
            for (String line : Files.readAllLines(windows)) {
                Matcher m = WINDOW.matcher(line);
                if (!m.matches()) continue;
                double cx = Double.parseDouble(m.group(2)) * blocksPerMapPx, cz = Double.parseDouble(m.group(3)) * blocksPerMapPx;
                double r = Double.parseDouble(m.group(4)) * blocksPerMapPx;
                int s = Integer.parseInt(m.group(5));
                int x0 = (int) Math.floor((cx - r) / s) * s, z0 = (int) Math.floor((cz - r) / s) * s;
                int n = (int) Math.ceil(2 * r / s) + 1;
                long t0 = System.nanoTime();
                dump(out, m.group(1), x0, z0, n, n, s, biomeIds, biomeNames);
                meta.add(String.format("window %s %d %d %d %d %d %.0fs", m.group(1), x0, z0, n, n, s, (System.nanoTime() - t0) / 1e9));
            }
        }
        Files.write(out.resolve("biomes.txt"), biomeNames);
        Files.write(out.resolve("meta.txt"), meta);
        System.out.println("TERRAIN DUMP -> " + out);
        context.complete();
    }

    // the runtime frees regions only as server ticks pass, and none pass during the dump
    private static void dropRegions(MiddleEarthMapRuntime map) {
        try {
            java.lang.reflect.Field regions = MiddleEarthMapRuntime.class.getDeclaredField("regions");
            regions.setAccessible(true);
            ((Map<?, ?>) regions.get(map)).clear();
            java.lang.reflect.Field epoch = MiddleEarthMapRuntime.class.getDeclaredField("purgeEpoch");
            epoch.setAccessible(true);
            ((java.util.concurrent.atomic.AtomicInteger) epoch.get(map)).incrementAndGet();
            java.lang.reflect.Field slots = MiddleEarthMapRuntime.class.getDeclaredField("slots");
            slots.setAccessible(true);
            java.util.concurrent.atomic.AtomicReferenceArray<?> s = (java.util.concurrent.atomic.AtomicReferenceArray<?>) slots.get(map);
            for (int i = 0; i < s.length(); i++) s.set(i, null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    // samples a w x h grid from (x0, z0), one row per task, region band by region band so the map cache stays small
    private static final int HEIGHT_OFFSET = Integer.getInteger("middleearth.dumpHeightOffset", 0);

    private static void dump(Path out, String name, int x0, int z0, int w, int h, int stride,
                             Map<String, Integer> biomeIds, List<String> biomeNames) throws IOException {
        MiddleEarthMapRuntime map = MiddleEarthMapRuntime.getInstance();
        float[] heights = new float[w * h];
        short[] biomes = new short[w * h];
        short[] water = new short[w * h];
        int bandRows = Math.max(1, MiddleEarthMapConfigs.REGION_SIZE * MiddleEarthMapConfigs.PIXEL_WEIGHT / stride);
        for (int band = 0; band < h; band += bandRows) {
            int end = Math.min(h, band + bandRows);
            IntStream.range(band, end).parallel().forEach(j -> {
                int z = z0 + j * stride;
                for (int i = 0; i < w; i++) {
                    int x = x0 + i * stride;
                    // samples may be taken at the relief cell centres (offset 16) instead of their corners
                    heights[j * w + i] = MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x + HEIGHT_OFFSET, z + HEIGHT_OFFSET);
                    MapBasedCustomBiome biome = map.getBiome(x + HEIGHT_OFFSET, z + HEIGHT_OFFSET);
                    String key = biome.getBiomeKey().getValue().getPath();
                    int id;
                    synchronized (biomeIds) {
                        id = biomeIds.computeIfAbsent(key, k -> { biomeNames.add(k); return biomeNames.size() - 1; });
                    }
                    biomes[j * w + i] = (short) id;
                    int sx = x + HEIGHT_OFFSET, sz = z + HEIGHT_OFFSET;
                    int top = Math.max(Math.max(MiddleEarthHeightMap.waterHeight(biome, sx, sz), MiddleEarthHeightMap.riverWaterY(sx, sz)), LoreStreams.waterTop(sx, sz));
                    water[j * w + i] = top > heights[j * w + i] ? (short) top : Short.MIN_VALUE;
                }
            });
            dropRegions(map);
        }
        ByteBuffer hb = ByteBuffer.allocate(heights.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        hb.asFloatBuffer().put(heights);
        Files.write(out.resolve(name + ".f32"), hb.array());
        ByteBuffer bb = ByteBuffer.allocate(biomes.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        bb.asShortBuffer().put(biomes);
        Files.write(out.resolve(name + ".u16"), bb.array());
        ByteBuffer wb = ByteBuffer.allocate(water.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        wb.asShortBuffer().put(water);
        Files.write(out.resolve(name + ".w16"), wb.array());
    }
}

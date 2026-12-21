package net.sevenstars.middleearth.features.generation.chunkgen.map;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

// Our lowland landforms (LandformShape), read from data/middle-earth/worldgen/landforms.json and blended across
// biome borders. Rivers and shores flatten them out.
final class OwnTerrain {
    private static final Logger LOGGER = LoggerFactory.getLogger("middle-earth/terrain");
    private static final String FILE = "/data/middle-earth/worldgen/landforms.json";
    private static final Landform[] LANDFORMS;
    private static final Map<String, Integer> BY_BIOME = new HashMap<>();
    private static final BiomeShareGrid GRID;
    private static final ThreadLocal<float[]> SHARES;
    private static final float MIN_SHARE = 0.001f;
    private static final double SHORE_START = 1;
    private static final double SHORE_WIDTH = 6;
    private static final float WETLAND_RIVER_FADE = 3;

    static {
        Landform[] read = new Landform[0];
        try (InputStream in = OwnTerrain.class.getResourceAsStream(FILE)) {
            if (in != null) {
                Gson gson = new Gson();
                JsonObject root = gson.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
                read = gson.fromJson(root.get("landforms"), Landform[].class);
            } else {
                LOGGER.warn("No {}, lowlands stay flat", FILE);
            }
        } catch (Exception e) {
            LOGGER.error("Could not read {}", FILE, e);
        }
        LANDFORMS = read;
        for (int i = 0; i < LANDFORMS.length; i++) {
            for (String biome : LANDFORMS[i].biomes) BY_BIOME.put(biome.contains(":") ? biome : "middle-earth:" + biome, i);
        }
        GRID = new BiomeShareGrid(LANDFORMS.length, OwnTerrain::weigh);
        SHARES = ThreadLocal.withInitial(() -> new float[LANDFORMS.length]);
    }

    private OwnTerrain() {
    }

    static float raise(int x, int z, float height) {
        if (LANDFORMS.length == 0) return height;
        float[] shares = SHARES.get();
        GRID.sharesAt(x, z, shares);
        boolean any = false;
        for (float share : shares) any |= share > MIN_SHARE;
        if (!any) return height;

        float river = MiddleEarthHeightMap.riverDepth(x, z);
        float fade = MiddleEarthHeightMap.riverFade(river);
        if (fade <= 0) return height;

        // ground already at the water line keeps its shape; wetlands sit on it instead
        double surface = MiddleEarthChunkGenerator.DIRT_HEIGHT + height;
        // the same still-water level the chunk fills to (lifted marshes and lakes included), or marshes dig pits below it
        int waterHeight = MiddleEarthHeightMap.waterHeight(MiddleEarthMapRuntime.getInstance().getBiome(x, z), x, z);
        float shore = (float) Math.clamp((surface - waterHeight - SHORE_START) / SHORE_WIDTH, 0, 1);
        int seed = (int) (MiddleEarthHeightMap.getSeed() ^ (MiddleEarthHeightMap.getSeed() >>> 32));

        double change = 0;
        for (int i = 0; i < LANDFORMS.length; i++) {
            float share = shares[i];
            if (share <= MIN_SHARE) continue;
            Landform f = LANDFORMS[i];
            // the Harad desert levels its oases, so it needs the ground it stands on
            double blocks = f.shape.equals("dune_sea") ? HaradDesert.height(x, z, height) : LandformShape.height(f, x, z, seed);
            if (f.shape.equals("wetland")) {
                blocks += waterHeight - surface;
                change += share * blocks * Math.max(0, 1 - river / WETLAND_RIVER_FADE);
            } else {
                change += share * blocks * shore;
            }
        }
        return height + (float) (fade * change);
    }

    // per biome object, so the hot path never builds the id's string
    private static final java.util.Map<MapBasedCustomBiome, Integer> INDEX = new java.util.concurrent.ConcurrentHashMap<>();

    private static void weigh(MapBasedCustomBiome[] biomes, float[] shares) {
        for (MapBasedCustomBiome biome : biomes) {
            int i = INDEX.computeIfAbsent(biome, b -> {
                Integer v = b.getBiomeKey() != null ? BY_BIOME.get(b.getBiomeKey().getValue().toString()) : null;
                return v != null ? v : -1;
            });
            if (i >= 0) shares[i] += 1f / BiomeShareGrid.SAMPLES;
        }
    }
}

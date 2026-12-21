package net.sevenstars.middleearth.features.generation.map;

import net.sevenstars.middleearth.MiddleEarth;

public class MiddleEarthMapConfigs {
    public static final boolean FORCE_GENERATION = false;
    /**
     * Map Iteration Explanation :
     * 1 : 6000 (24,000);
     * 2 : 12 000 (48,000);
     * 3 : 24 000 (96,000);
     * 4 : 48 000 (192,000);
     * 5 : 96 000 (384,000);
     * 6 : 192 000 (768,000);
     * 7 : 384 000 (1,536,000);
     */
    public static final int MAP_ITERATION = Integer.getInteger("middleearth.mapIteration", 4);
    /**
     *  Current image is 3000 x 3000, should be a common divider;
     */
    public static final int REGION_SIZE = 3000;
    public static final int PIXEL_WEIGHT = 4;
    public static final int FULL_MAP_SIZE = (int) (REGION_SIZE * Math.pow(2, MAP_ITERATION) * PIXEL_WEIGHT);

    // Part of the folder the baked map data lives in, so a changed bake is picked up instead of the old files
    public static final String MAP_DATA_VERSION = MiddleEarth.MOD_VERSION + "-" + System.getProperty("middleearth.mapData", "relief1");
    // under the game directory, not the working directory, so launchers and dedicated servers started elsewhere agree
    public static final String GAME_DIR = gameDir();
    public static final String MOD_DATA_ROOT = GAME_DIR + "data/";
    public static final String MOD_DATA_MOD_ROOT = GAME_DIR + "data/me/";
    public static final String MOD_DATA = MOD_DATA_MOD_ROOT + MAP_DATA_VERSION;
    public static final String BIOME_PATH = "%s/biomes/i_%s".formatted(MOD_DATA, "%s");
    public static final String HEIGHT_PATH = "%s/heights/i_%s".formatted(MOD_DATA, MAP_ITERATION);
    public static final String BASE_HEIGHT_PATH = "%s/heights/base".formatted(MOD_DATA);
    public static final String BASE_HEIGHT_IMAGE_NAME = "/base_height.png";
    public static final String BASE_EDGE_IMAGE_NAME = "/base_edge.png";
    public static final String BASE_DEPTH_IMAGE_NAME = "/base_depth.png";
    // initial map pixels to a pixel of the depth map, which is smooth enough for bilinear sampling
    public static final int DEPTH_STEP = 4;
    public static final int DEPTH_DILATION = 10; // initial map pixels
    public static final float DEPTH_BLUR = 9; // sigma, in initial map pixels; the kernel stops at 2.5 sigma
    public static final float DEPTH_CUTOFF = 6; // blocks of baked depth that count as none, the rest is stretched back to the full depth
    public static final String IMAGE_NAME = "/%s_%s.png";
    public static final String INITIAL_IMAGE = "assets/%s/textures/map.png".formatted(MiddleEarth.MOD_ID);
    // heap one height-bake task can hold at once: a padded biome region, its neighbours while drawn, the work arrays
    public static final long BAKE_TASK_BYTES = 450L << 20;
    public static final int BIOME_VALIDATION_TICK_DELAY = 1000;
    public static final int BIOME_VALIDATION_BLOCK_DELAY = 5000;
    public final static int BIOME_VALIDATION_DIST_CHECK = 2000;

    /** bake threads: one per core, but no more than the free heap holds tasks, so a 2 GB launcher default bakes slower instead of running out */
    public static int bakeThreads() {
        Integer forced = Integer.getInteger("middleearth.bakeThreads");
        if (forced != null && forced > 0) return forced;
        Runtime rt = Runtime.getRuntime();
        long headroom = rt.maxMemory() - (rt.totalMemory() - rt.freeMemory());
        int byHeap = (int) Math.max(1, headroom / BAKE_TASK_BYTES);
        return Math.max(1, Math.min(rt.availableProcessors(), byHeap));
    }

    private static String gameDir() {
        java.nio.file.Path dir;
        try {
            dir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir();
        } catch (Throwable notUnderFabric) {
            dir = java.nio.file.Path.of("");
        }
        String s = dir.toAbsolutePath().normalize().toString().replace('\\', '/');
        return s.endsWith("/") ? s : s + "/";
    }
}

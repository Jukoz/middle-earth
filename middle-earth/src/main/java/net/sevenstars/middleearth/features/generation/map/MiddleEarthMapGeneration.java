package net.sevenstars.middleearth.features.generation.map;

import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.utils.resources.FileType;
import net.sevenstars.middleearth.utils.resources.FileUtils;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.map.ImageUtils;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bakes the map data under the game directory on first launch: the biome regions of every iteration, the base height,
 * edge and depth images, then a height image per region. Each image is written whole (a temp file moved into place),
 * so a bake stopped part way resumes from the regions already done. The bake runs on as many threads as the heap
 * holds tasks, and any failure stops the launch with the reason instead of leaving the map with holes.
 */
public class MiddleEarthMapGeneration {
    public static int CURRENT_ITERATION = 0;

    private final FileUtils fileUtils;
    private static final int WATER_BUFFER = 16;
    private static final float WATER_HEIGHT_MULTIPLIER = 1.0f;
    private static BufferedImage baseHeightImage;
    private static BufferedImage edgeHeightImage;

    private static BufferedImage initialMap;
    private static boolean bundled, announced;

    /** before each bake stage: shown on the client's progress screen, and said once in the log without a usable bundle */
    private static void announceBuild(String stage) {
        MapPreparation.stage(MapPreparation.BAKE, stage, 0, 0);
        if (bundled || announced) return;
        announced = true;
        MiddleEarth.LOGGER.logInfoMsg("No bundled map: building it now (first launch only)");
    }

    public MiddleEarthMapGeneration() throws Exception {
        fileUtils = FileUtils.getInstance();
        generate();
    }

    public void generate() throws Exception {
        // the painted map and base height are only needed while baking: holding them after costs ~63 MB of heap
        try {
            bake();
        } finally {
            initialMap = null;
            baseHeightImage = null;
        }
    }

    private void bake() throws Exception {
        MiddleEarth.LOGGER.logInfoMsg("");
        MiddleEarth.LOGGER.logInfoMsg("================ MiddleEarthMapGeneration ================");
        MapDataCleanup.deleteStale();

        try{
            initialMap = getInitialImage();
            if(initialMap == null){
                throw new Exception(this + " : The image of the map in resource has created an error and operation cannot continue.");
            }
        } catch (Exception e){
            MiddleEarth.LOGGER.logError("MiddleEarthMapGeneration::generate() - Fetch Initial Map", e);
        }

        // the bundle holds the images only: the relief, and anything a failed unpack left out, are still built below
        bundled = MapBundle.unpack() != MapBundle.Result.NO_BUNDLE;

        net.sevenstars.middleearth.features.generation.chunkgen.map.ReliefPack.ensure();

        MiddleEarth.LOGGER.logInfoMsg("Validating initial map BIOME colors;");
        if(!validateBaseColors(initialMap)) return;

        // river heads are trimmed against the painted base height before anything else bakes
        MiddleEarth.LOGGER.logInfoMsg("Validating initial map HEIGHT MODIFIER generation availability;");
        if(!validateBaseHeightDatas()){
            announceBuild("base height");
            MiddleEarth.LOGGER.logInfoMsg("Begin initial map HEIGHT MODIFIER generation;");
            generateBaseHeightImage(initialMap);
        }
        initialMap = RiverHeads.trim(initialMap, baseHeightImage);

        MiddleEarth.LOGGER.logInfoMsg("Validating BIOME generation availability;");
        int iterationToGenerate = (MiddleEarthMapConfigs.FORCE_GENERATION)
                ? MiddleEarthMapConfigs.MAP_ITERATION + 1
                : findAmountOfIterationToGenerate(initialMap);

        if(iterationToGenerate > 0){
            announceBuild("biomes");
            MiddleEarth.LOGGER.logInfoMsg("Begin BIOME generation;");
            generateBiomes(initialMap, iterationToGenerate);
        }

        if(!present(MiddleEarthMapConfigs.BASE_HEIGHT_PATH + MiddleEarthMapConfigs.BASE_EDGE_IMAGE_NAME)) {
            announceBuild("edges");
            MiddleEarth.LOGGER.logInfoMsg("Begin EDGE generation;");
            generateBaseEdgeImage(initialMap);
        }

        if(!present(MiddleEarthMapConfigs.BASE_HEIGHT_PATH + MiddleEarthMapConfigs.BASE_DEPTH_IMAGE_NAME)) {
            announceBuild("depth");
            MiddleEarth.LOGGER.logInfoMsg("Begin DEPTH generation;");
            generateBaseDepthImage(initialMap);
        }


        MiddleEarth.LOGGER.logInfoMsg("Validating HEIGHT generation availability;");
        if(!validateHeightDatas(initialMap)){
            announceBuild("heights");
            MiddleEarth.LOGGER.logInfoMsg("Begin HEIGHT generation;");
            generateHeight(initialMap);
        }
    }

    /** the edge image baked this launch, handed over once so only its reader keeps it; null when it came from disk */
    public static synchronized BufferedImage takeEdgeHeightImage() {
        BufferedImage image = edgeHeightImage;
        edgeHeightImage = null;
        return image;
    }

    private boolean validateBaseColors(BufferedImage initialMap) {
        if(initialMap == null)
            return false;
        for(int x = 0; x < initialMap.getWidth(); x++){
            for(int y = 0; y < initialMap.getWidth(); y++){
                try{
                    MapBasedBiomePool.getBiomeByColor(initialMap.getRGB(x,y));
                } catch (Exception e) {
                    MiddleEarth.LOGGER.logError("MiddleEarthMapGeneration::Cannot find color at [%s,%s] in the inital map".formatted(x,y));
                    return false;
                }
            }
        }
        return true;
    }

    private BufferedImage getInitialImage(){
        MiddleEarth.LOGGER.logInfoMsg("Validating ORIGINAL image existence;");
        BufferedImage initialImage = fileUtils.getResourceImage(MiddleEarthMapConfigs.INITIAL_IMAGE);
        if(initialImage == null){
            MiddleEarth.LOGGER.logError("Initial map image couldn't be found!");
            return null;
        }
        MiddleEarth.LOGGER.logInfoMsg("Validating ORIGINAL image size;");
        if(initialImage.getWidth() % MiddleEarthMapConfigs.REGION_SIZE != 0 || initialImage.getHeight() % MiddleEarthMapConfigs.REGION_SIZE != 0){
            MiddleEarth.LOGGER.logError("Initial map image has the wrong size!");
            return null;
        }

        return initialImage;
    }

    private int findAmountOfIterationToGenerate(BufferedImage initialMap) {
        if(initialMap == null)
            return 0;
        int currentRegionAmountX = initialMap.getWidth() / MiddleEarthMapConfigs.REGION_SIZE;
        int currentRegionAmountY = initialMap.getHeight() / MiddleEarthMapConfigs.REGION_SIZE;
        int absoluteMapIteration = MiddleEarthMapConfigs.MAP_ITERATION + 1;

        for(int i = 0; i < absoluteMapIteration; i++){
            if(i > 0){
                currentRegionAmountX *= 2;
                currentRegionAmountY *= 2;
            }

            for(int x = 0; x < currentRegionAmountX; x ++){
                for(int y = 0; y < currentRegionAmountY; y ++) {
                    String path = MiddleEarthMapConfigs.BIOME_PATH.formatted(i) + MiddleEarthMapConfigs.IMAGE_NAME.formatted(x,y);
                    if(!present(path)){
                        return absoluteMapIteration - i;
                    }
                }
            }
        }
        return 0;
    }

    private void generateBiomes(BufferedImage initialImage, int missingIterationAmount) {
        int startingIteration = MiddleEarthMapConfigs.MAP_ITERATION + 1 - missingIterationAmount;
        if(startingIteration == 0){
            generateInitialBiomes(initialImage);
            startingIteration ++;
        }
        for(int i = startingIteration; i < MiddleEarthMapConfigs.MAP_ITERATION + 1; i ++){
            CURRENT_ITERATION = i;

            int regionAmountX = (int) (initialImage.getWidth() / MiddleEarthMapConfigs.REGION_SIZE * Math.pow(2, i - 1));
            int regionAmountY = (int) (initialImage.getHeight() / MiddleEarthMapConfigs.REGION_SIZE * Math.pow(2, i - 1));

            List<Runnable> tasks = new ArrayList<>();
            for(int x = 0; x < regionAmountX; x++){
                for(int y = 0; y < regionAmountY; y++){
                    int finalI = i;
                    int finalX = x;
                    int finalY = y;
                    tasks.add(() -> {
                        String path = MiddleEarthMapConfigs.BIOME_PATH.formatted(finalI - 1) + MiddleEarthMapConfigs.IMAGE_NAME.formatted(finalX, finalY);
                        BufferedImage parent = fileUtils.getRunImage(path);
                        if (parent == null) throw new IllegalStateException("biome region " + path + " is missing or unreadable");
                        BufferedImage[][] subidivedRegions = ImageUtils.subdivide(parent);

                        for(int j = 0; j < 2; j ++){
                            for(int k = 0; k < 2; k ++){
                                writeImage(
                                        subidivedRegions[j][k],
                                        MiddleEarthMapConfigs.BIOME_PATH.formatted(finalI),
                                        MiddleEarthMapConfigs.IMAGE_NAME.formatted((finalX * 2) + j, (finalY * 2) + k)
                                );
                            }
                        }
                    });
                }
            }
            runAll("biomes i_" + i, tasks);
        }
    }

    private void generateInitialBiomes(BufferedImage initialImage){
        if(initialImage.getWidth() != MiddleEarthMapConfigs.REGION_SIZE || initialImage.getWidth() !=  MiddleEarthMapConfigs.REGION_SIZE){
            MiddleEarth.LOGGER.logError("Need to regenerate height files: Need splitting for the initial image!");
            for(int i = 0; i < initialImage.getWidth() / MiddleEarthMapConfigs.REGION_SIZE; i++){
                for(int j = 0; j < initialImage.getHeight() / MiddleEarthMapConfigs.REGION_SIZE; j++){
                    BufferedImage newImage = initialImage.getSubimage(MiddleEarthMapConfigs.REGION_SIZE * i, MiddleEarthMapConfigs.REGION_SIZE * j, MiddleEarthMapConfigs.REGION_SIZE, MiddleEarthMapConfigs.REGION_SIZE);
                    fileUtils.saveImage(newImage, MiddleEarthMapConfigs.BIOME_PATH.formatted(0), MiddleEarthMapConfigs.IMAGE_NAME.formatted(i,j), FileType.Png);
                }
            }
        } else {
            fileUtils.saveImage(initialImage, MiddleEarthMapConfigs.BIOME_PATH.formatted(0), MiddleEarthMapConfigs.IMAGE_NAME.formatted(0,0), FileType.Png);
        }
    }

    private boolean validateHeightDatas(BufferedImage initialImage) {
        int regionAmountX = (int) (initialImage.getWidth() / MiddleEarthMapConfigs.REGION_SIZE * Math.pow(2, MiddleEarthMapConfigs.MAP_ITERATION));
        int regionAmountY = (int) (initialImage.getHeight() / MiddleEarthMapConfigs.REGION_SIZE * Math.pow(2, MiddleEarthMapConfigs.MAP_ITERATION));

        for(int x = 0; x < regionAmountX; x ++){
            for(int y = 0; y < regionAmountY; y ++) {
                String path = MiddleEarthMapConfigs.HEIGHT_PATH + MiddleEarthMapConfigs.IMAGE_NAME.formatted(x,y);
                if(!present(path)){
                    return false;
                }
            }
        }
        return true;
    }

    // base ME's blur in blocks (4-block pixels), so river banks keep base's shape on the doubled map
    private final static int HEIGHT_BLUR_SIZE = 17;
    private void generateHeight(BufferedImage initialImage) {
        long start = System.currentTimeMillis();

        int regionAmountX = (int) (initialImage.getWidth() / MiddleEarthMapConfigs.REGION_SIZE * Math.pow(2, MiddleEarthMapConfigs.MAP_ITERATION));
        int regionAmountY = (int) (initialImage.getHeight() / MiddleEarthMapConfigs.REGION_SIZE * Math.pow(2, MiddleEarthMapConfigs.MAP_ITERATION));

        List<Runnable> tasks = new ArrayList<>();
        for(int x = 0; x < regionAmountX; x++) {
            for (int y = 0; y < regionAmountY; y++) {
                int finalX = x;
                int finalY = y;
                // regions an interrupted bake already wrote are kept
                if (present(MiddleEarthMapConfigs.HEIGHT_PATH + MiddleEarthMapConfigs.IMAGE_NAME.formatted(x, y))) continue;
                tasks.add(() -> {
                    int padding = HEIGHT_BLUR_SIZE + PEAK_REACH;
                    BufferedImage biomes = fileUtils.getRunImageWithBorders(finalX, finalY, padding);
                    if (biomes == null) throw new IllegalStateException("biome region %d_%d is missing or unreadable".formatted(finalX, finalY));
                    BufferedImage heights = processHeightRegion(biomes,
                            MiddleEarthMapConfigs.REGION_SIZE, true, finalX, finalY, padding);
                    heights = heights.getSubimage(PEAK_REACH, PEAK_REACH,
                            heights.getWidth() - 2 * PEAK_REACH, heights.getHeight() - 2 * PEAK_REACH);
                    BufferedImage blurred = ImageUtils.blur(heights, HEIGHT_BLUR_SIZE, true);
                    writeImage(
                            blurred,
                            MiddleEarthMapConfigs.HEIGHT_PATH,
                            MiddleEarthMapConfigs.IMAGE_NAME.formatted(finalX, finalY)
                    );
                });
            }
        }
        runAll("heights", tasks);

        long finish = System.currentTimeMillis();
        long timeElapsed = finish - start;
        MiddleEarth.LOGGER.logInfoMsg("TIME BLUR FOR HEIGHT: " + timeElapsed);
    }

    private static boolean present(String path) {
        File f = new File(path);
        return f.isFile() && f.length() > 0;
    }

    // free disk the map images need, with a margin; the relief and the region cache check their own
    private static final long BAKE_DISK_BYTES = 512L << 20;

    /** written whole or not at all: a temp file moved into place, so an interrupted bake never leaves a cut-off image */
    private static void writeImage(BufferedImage image, String dir, String name) {
        try {
            Files.createDirectories(Path.of(dir));
            Path target = Path.of(dir + name);
            Path tmp = target.resolveSibling(target.getFileName() + ".part");
            if (!javax.imageio.ImageIO.write(image, FileType.Png.extension, tmp.toFile())) throw new IOException("no PNG writer");
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException("couldn't write map image " + dir + name, e);
        }
    }

    /** runs the tasks on the bake pool, logs progress, and rethrows the first failure with what to do about it */
    private static void runAll(String stage, List<Runnable> tasks) {
        if (tasks.isEmpty()) return;
        try {
            Path root = Path.of(MiddleEarthMapConfigs.MOD_DATA);
            Files.createDirectories(root);
            long free = Files.getFileStore(root).getUsableSpace();
            if (free < BAKE_DISK_BYTES)
                throw new IllegalStateException("Middle-earth needs %d MB of free disk space to bake its map into %s, only %d MB is free"
                        .formatted(BAKE_DISK_BYTES >> 20, root, free >> 20));
        } catch (IOException e) {
            throw new IllegalStateException("Middle-earth couldn't create its map data folder " + MiddleEarthMapConfigs.MOD_DATA, e);
        }
        int threads = Math.min(tasks.size(), MiddleEarthMapConfigs.bakeThreads());
        MiddleEarth.LOGGER.logInfoMsg("Baking map %s (first launch only): %d regions on %d threads, %d MB heap"
                .formatted(stage, tasks.size(), threads, Runtime.getRuntime().maxMemory() >> 20));
        AtomicInteger names = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(threads, r -> {
            Thread t = new Thread(r, "ME map bake " + names.incrementAndGet());
            t.setDaemon(true);
            return t;
        });
        ExecutorCompletionService<Void> done = new ExecutorCompletionService<>(pool);
        try {
            for (Runnable task : tasks) done.submit(task, null);
            long started = System.nanoTime(), logged = started;
            for (int i = 1; i <= tasks.size(); i++) {
                Future<Void> f = done.take();
                try {
                    f.get();
                } catch (ExecutionException e) {
                    throw bakeFailure(stage, e.getCause());
                }
                MapPreparation.stage(MapPreparation.BAKE, stage, i, tasks.size());
                long now = System.nanoTime();
                if (now - logged > 5_000_000_000L || i == tasks.size()) {
                    logged = now;
                    long elapsed = (now - started) / 1_000_000_000L;
                    long left = elapsed * (tasks.size() - i) / i;
                    MiddleEarth.LOGGER.logInfoMsg("Baking map %s: %d/%d (%d%%), %d s so far, about %d s left"
                            .formatted(stage, i, tasks.size(), i * 100 / tasks.size(), elapsed, left));
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Middle-earth map bake interrupted during " + stage, e);
        } finally {
            pool.shutdownNow();
        }
    }

    private static IllegalStateException bakeFailure(String stage, Throwable cause) {
        if (cause instanceof OutOfMemoryError) {
            return new IllegalStateException(("Middle-earth ran out of memory baking its map (%s) with %d MB of heap. "
                    + "Give Minecraft at least 3 GB (-Xmx3G), or start once with -Dmiddleearth.bakeThreads=1; "
                    + "the bake resumes from the regions already written.").formatted(stage, Runtime.getRuntime().maxMemory() >> 20), cause);
        }
        return new IllegalStateException("Middle-earth couldn't bake its map (%s): %s".formatted(stage, cause), cause);
    }

    private boolean validateBaseHeightDatas() {
        String path = MiddleEarthMapConfigs.BASE_HEIGHT_PATH + MiddleEarthMapConfigs.BASE_HEIGHT_IMAGE_NAME;
        if(!present(path)) return false;
        baseHeightImage = fileUtils.getRunImage(path);
        return baseHeightImage != null;
    }

    private final static int BASE_HEIGHT_BLUR_SIZE = 25;
    private void generateBaseHeightImage(BufferedImage initialMap) {
        baseHeightImage = ImageUtils.blur(processHeightRegion(initialMap, MiddleEarthMapConfigs.REGION_SIZE, false, 0,0, 0), BASE_HEIGHT_BLUR_SIZE, false);
        fileUtils.saveImage(baseHeightImage,
                MiddleEarthMapConfigs.BASE_HEIGHT_PATH,
                MiddleEarthMapConfigs.BASE_HEIGHT_IMAGE_NAME,
                FileType.Png
        );
    }
    private void generateBaseDepthImage(BufferedImage initialMap) {
        fileUtils.saveImage(ImageUtils.depth(initialMap, MiddleEarthMapConfigs.DEPTH_DILATION, MiddleEarthMapConfigs.DEPTH_BLUR, MiddleEarthMapConfigs.DEPTH_CUTOFF, MiddleEarthMapConfigs.DEPTH_STEP),
                MiddleEarthMapConfigs.BASE_HEIGHT_PATH,
                MiddleEarthMapConfigs.BASE_DEPTH_IMAGE_NAME,
                FileType.Png
        );
    }

    private void generateBaseEdgeImage(BufferedImage initialMap) {
        edgeHeightImage = ImageUtils.edge(initialMap);
        edgeHeightImage = ImageUtils.blur(edgeHeightImage, 15, false);
        fileUtils.saveImage(edgeHeightImage,
                MiddleEarthMapConfigs.BASE_HEIGHT_PATH,
                MiddleEarthMapConfigs.BASE_EDGE_IMAGE_NAME,
                FileType.Png
        );
    }

    // A peaks pixel stands at its biome's own height; around it a cone falls by PEAK_SLOPE map units per pixel until it
    // meets the blended terrain, so summits keep their full height and their flanks stay smooth.
    private static final float PEAK_SLOPE = 0.8f;
    static final int PEAK_REACH = 128; // pixels a cone can reach, the padding each region is baked with
    private static final boolean PEAK_CONES = "true".equals(System.getProperty("middleearth.peakCones"));

    private static boolean isPeak(MapBasedCustomBiome biome) {
        String path = biome.getBiomeKey().getValue().getPath();
        return path.endsWith("_peaks") || path.equals("mount_doom");
    }

    // the mountain families with peaks: a cone lifts only its range's own biomes, never rivers, lakes or the lowland around
    private static java.util.List<String> peakFamilies;

    private static boolean inPeakRange(MapBasedCustomBiome biome) {
        if (peakFamilies == null) {
            java.util.List<String> families = new java.util.ArrayList<>();
            for (MapBasedCustomBiome b : MapBasedBiomePool.getMapBiomes().values()) {
                if (b.getBiomeKey() == null || !isPeak(b)) continue;
                String path = b.getBiomeKey().getValue().getPath();
                families.add(path.endsWith("_peaks") ? path.substring(0, path.length() - "_peaks".length()) : path);
            }
            peakFamilies = families;
        }
        if (MapBasedBiomePool.waterBiomes.contains(biome.getBiomeKey()) || MapBasedBiomePool.riverbiomes.contains(biome.getBiomeKey())) return false;
        String path = biome.getBiomeKey().getValue().getPath();
        if (path.contains("pond") || path.contains("lake") || path.contains("river")) return false;
        for (String family : peakFamilies) if (path.startsWith(family)) return true;
        return false;
    }

    // pixels over which a raise fades in from the nearest valley, river or lowland, so those keep their gentle aprons
    private static final float PEAK_APRON = 24f;

    // chamfer distance to the nearest pixel that may not be lifted
    private static float[] distanceFrom(boolean[] liftable, int width, int height) {
        float[] d = new float[width * height];
        for (int i = 0; i < d.length; i++) d[i] = liftable[i] ? 1e6f : 0f;
        float diag = 1.4142135f;
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                int i = z * width + x;
                float v = d[i];
                if (x > 0) v = Math.min(v, d[i - 1] + 1);
                if (z > 0) v = Math.min(v, d[i - width] + 1);
                if (x > 0 && z > 0) v = Math.min(v, d[i - width - 1] + diag);
                if (x < width - 1 && z > 0) v = Math.min(v, d[i - width + 1] + diag);
                d[i] = v;
            }
        }
        for (int z = height - 1; z >= 0; z--) {
            for (int x = width - 1; x >= 0; x--) {
                int i = z * width + x;
                float v = d[i];
                if (x < width - 1) v = Math.min(v, d[i + 1] + 1);
                if (z < height - 1) v = Math.min(v, d[i + width] + 1);
                if (x < width - 1 && z < height - 1) v = Math.min(v, d[i + width + 1] + diag);
                if (x > 0 && z < height - 1) v = Math.min(v, d[i + width - 1] + diag);
                d[i] = v;
            }
        }
        return d;
    }

    // max-plus chamfer: each pixel takes the highest cone over it
    private static void raiseCones(float[] cone, int width, int height) {
        float straight = PEAK_SLOPE, diag = PEAK_SLOPE * 1.4142135f;
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                int i = z * width + x;
                float v = cone[i];
                if (x > 0) v = Math.max(v, cone[i - 1] - straight);
                if (z > 0) v = Math.max(v, cone[i - width] - straight);
                if (x > 0 && z > 0) v = Math.max(v, cone[i - width - 1] - diag);
                if (x < width - 1 && z > 0) v = Math.max(v, cone[i - width + 1] - diag);
                cone[i] = v;
            }
        }
        for (int z = height - 1; z >= 0; z--) {
            for (int x = width - 1; x >= 0; x--) {
                int i = z * width + x;
                float v = cone[i];
                if (x < width - 1) v = Math.max(v, cone[i + 1] - straight);
                if (z < height - 1) v = Math.max(v, cone[i + width] - straight);
                if (x < width - 1 && z < height - 1) v = Math.max(v, cone[i + width + 1] - diag);
                if (x > 0 && z < height - 1) v = Math.max(v, cone[i + width - 1] - diag);
                cone[i] = v;
            }
        }
    }


    // Painted rivers are twice base width on the doubled map: each river keeps the inner RIVER_WIDTH of its cross-section,
    // never less than its centre line. Lakes, ponds, marshes and deltas keep their full size.
    private static final java.util.Set<net.minecraft.registry.RegistryKey<net.minecraft.world.biome.Biome>> NARROWED_RIVERS = java.util.Set.of(
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.RIVER,
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.GREAT_RIVER,
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.MIRKWOOD_RIVER,
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.MORGUL_RIVER,
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.NURN_RIVER,
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.MOUNTAIN_STREAM,
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.WOODLAND_RIVER,
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.MARSH_RIVER,
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.SOUTHERN_RIVER,
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.COLD_RIVER,
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.BLIGHTED_RIVER,
            net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.FROZEN_RIVER);
    // a kept river is the union of discs along the water's centre line, each this share of the distance to land;
    // 0.42 measured to give half the painted width, since the discs overlap past their own radius
    private static final float DISC_SHARE = 0.42f;
    // other water (lakes, ponds, sea) joins the centre line only this close to a river, so a mouth reaches the lake
    private static final int MOUTH_BAND = 24;

    // The centre line of all water is thinned with its topology kept, so a tributary's line runs on through any junction
    // into the river or lake it joins and the narrowed channels stay connected. River pixels outside every disc turn into
    // bank: no water, and the nearest bank's height.
    private static void narrowRivers(BufferedImage region, boolean[] river, boolean[] water, int[] reds, int width) {
        int n = width * width;
        boolean any = false;
        for (int i = 0; i < n && !any; i++) any = river[i];
        if (!any) return;
        float[] toRiver = distanceFrom(notOf(river), width, width);
        boolean[] lines = new boolean[n];
        for (int i = 0; i < n; i++) lines[i] = river[i] || (water[i] && toRiver[i] <= MOUTH_BAND);
        float[] toLand = distanceFrom(water, width, width);
        thin(lines, width);
        // a local top of the distance to land always counts as centre line, so thinning can't erase a small blob
        for (int i = 0; i < n; i++) {
            if (lines[i] || !river[i]) continue;
            int x = i % width, z = i / width;
            if (x == 0 || z == 0 || x == width - 1 || z == width - 1) continue;
            float v = toLand[i];
            boolean top = v > 0;
            for (int dz = -1; dz <= 1 && top; dz++) for (int dx = -1; dx <= 1; dx++) if (toLand[i + dz * width + dx] > v) { top = false; break; }
            lines[i] = top;
        }
        float[] disc = toRiver;
        for (int i = 0; i < n; i++) disc[i] = lines[i] ? Math.max(1f, DISC_SHARE * toLand[i]) : -1e6f;
        spreadDiscs(disc, width);
        int[] bank = nearestBankRed(river, water, reds, width);
        for (int i = 0; i < n; i++) {
            if (!river[i] || disc[i] >= 0) continue;
            int x = i % width, z = i / width;
            int rgb = region.getRGB(x, z);
            region.setRGB(x, z, (Math.min(255, bank[i]) << 16) | (rgb & 0x00FF00));
        }
    }

    private static boolean[] notOf(boolean[] a) {
        boolean[] b = new boolean[a.length];
        for (int i = 0; i < a.length; i++) b[i] = !a[i];
        return b;
    }

    // max-plus chamfer at slope 1: a pixel is inside some disc where the spread value stays >= 0
    private static void spreadDiscs(float[] c, int width) {
        float diag = 1.4142135f;
        for (int z = 0; z < width; z++) for (int x = 0; x < width; x++) {
            int i = z * width + x;
            float v = c[i];
            if (x > 0) v = Math.max(v, c[i - 1] - 1);
            if (z > 0) v = Math.max(v, c[i - width] - 1);
            if (x > 0 && z > 0) v = Math.max(v, c[i - width - 1] - diag);
            if (x < width - 1 && z > 0) v = Math.max(v, c[i - width + 1] - diag);
            c[i] = v;
        }
        for (int z = width - 1; z >= 0; z--) for (int x = width - 1; x >= 0; x--) {
            int i = z * width + x;
            float v = c[i];
            if (x < width - 1) v = Math.max(v, c[i + 1] - 1);
            if (z < width - 1) v = Math.max(v, c[i + width] - 1);
            if (x < width - 1 && z < width - 1) v = Math.max(v, c[i + width + 1] - diag);
            if (x > 0 && z < width - 1) v = Math.max(v, c[i + width - 1] - diag);
            c[i] = v;
        }
    }

    // Zhang-Suen thinning in place, visiting only pixels still set
    private static void thin(boolean[] img, int width) {
        int[] active = new int[img.length];
        int count = 0;
        for (int i = 0; i < img.length; i++) {
            int x = i % width, z = i / width;
            if (img[i] && x > 0 && z > 0 && x < width - 1 && z < width - 1) active[count++] = i;
        }
        int[] remove = new int[count];
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int step = 0; step < 2; step++) {
                int r = 0, keep = 0;
                for (int k = 0; k < count; k++) {
                    int i = active[k];
                    if (!img[i]) continue;
                    active[keep++] = i;
                    boolean p2 = img[i - width], p3 = img[i - width + 1], p4 = img[i + 1], p5 = img[i + width + 1];
                    boolean p6 = img[i + width], p7 = img[i + width - 1], p8 = img[i - 1], p9 = img[i - width - 1];
                    int b = (p2?1:0)+(p3?1:0)+(p4?1:0)+(p5?1:0)+(p6?1:0)+(p7?1:0)+(p8?1:0)+(p9?1:0);
                    if (b < 2 || b > 6) continue;
                    int a = (!p2&&p3?1:0)+(!p3&&p4?1:0)+(!p4&&p5?1:0)+(!p5&&p6?1:0)+(!p6&&p7?1:0)+(!p7&&p8?1:0)+(!p8&&p9?1:0)+(!p9&&p2?1:0);
                    if (a != 1) continue;
                    if (step == 0 ? (p2 && p4 && p6) || (p4 && p6 && p8) : (p2 && p4 && p8) || (p2 && p6 && p8)) continue;
                    remove[r++] = i;
                }
                count = keep;
                for (int k = 0; k < r; k++) img[remove[k]] = false;
                if (r > 0) changed = true;
            }
        }
    }

    // each river pixel's nearest dry pixel's red, by a two-pass chamfer carrying the source
    private static int[] nearestBankRed(boolean[] river, boolean[] water, int[] reds, int width) {
        int n = width * width;
        float[] d = new float[n];
        int[] src = new int[n];
        for (int i = 0; i < n; i++) { d[i] = river[i] || water[i] ? 1e6f : 0; src[i] = i; }
        float diag = 1.4142135f;
        int[][] fwd = {{-1, 0}, {0, -1}, {-1, -1}, {1, -1}};
        for (int pass = 0; pass < 2; pass++) {
            for (int k = 0; k < n; k++) {
                int i = pass == 0 ? k : n - 1 - k;
                int x = i % width, z = i / width;
                for (int[] o : fwd) {
                    int nx = x + (pass == 0 ? o[0] : -o[0]), nz = z + (pass == 0 ? o[1] : -o[1]);
                    if (nx < 0 || nz < 0 || nx >= width || nz >= width) continue;
                    int j = nz * width + nx;
                    float c = d[j] + (o[0] != 0 && o[1] != 0 ? diag : 1);
                    if (c < d[i]) { d[i] = c; src[i] = src[j]; }
                }
            }
        }
        for (int i = 0; i < n; i++) src[i] = reds[src[i]];
        return src;
    }

    private static BufferedImage processHeightRegion(BufferedImage biomeImage, int size, boolean hasBaseImage, int imageX, int imageZ, int brushSize) {
        BufferedImage newHeightRegion = new BufferedImage(size + brushSize*2, size + brushSize*2, BufferedImage.TYPE_INT_RGB);
        int width = size + brushSize*2;
        float[] cone = hasBaseImage && PEAK_CONES ? new float[width * width] : null;
        if(cone != null) java.util.Arrays.fill(cone, -1);
        int[] reds = new int[width * width];
        boolean[] liftable = cone != null ? new boolean[width * width] : null;
        boolean[] narrow = hasBaseImage ? new boolean[width * width] : null;
        boolean[] wet = hasBaseImage ? new boolean[width * width] : null;

        for (int x = 0; x < size + brushSize*2; x++) {
            for (int z = 0; z < size + brushSize*2; z++) {
                try {
                    MapBasedCustomBiome biome = MapBasedBiomePool.getBiomeByColor(biomeImage.getRGB(x, z));
                    int height = biome.getHeight();
                    if(height > 255){
                        height = 255;
                    }

                    int waterHeightDifference = biome.getWaterHeight() - MapBasedCustomBiome.DEFAULT_WATER_HEIGHT;
                    int water = 0;
                    int waterHeight = height - waterHeightDifference;
                    if(waterHeight < 0) {
                        water = (int) Math.abs((waterHeight * WATER_HEIGHT_MULTIPLIER) - WATER_BUFFER);
                        height = Math.max(0, height);
                    }

                    short noiseModifier = (short) (biome.getBiomeData().noiseModifier * 127);

                    Color heightModifier = (hasBaseImage)
                            ? getBaseImageHeightModifier(x, z, imageX, imageZ, brushSize)
                            : new Color(Math.abs(height), noiseModifier, 0);

                    double own = biome.getBiomeData().heightModifier;
                    int red = (int)Math.round((own * ((double)Math.abs(height)) + (1 - own) * (double)heightModifier.getRed()));
                    reds[z * width + x] = red;
                    if(cone != null && isPeak(biome) && height > red) cone[z * width + x] = height;
                    if(liftable != null) liftable[z * width + x] = inPeakRange(biome);
                    if(narrow != null) narrow[z * width + x] = NARROWED_RIVERS.contains(biome.getBiomeKey());

                    int green = (int)((noiseModifier + heightModifier.getGreen()) / 2f);

                    if(wet != null) wet[z * width + x] = water > 0;
                    Color newColor = new Color(red, green, water);

                    newHeightRegion.setRGB(x, z, newColor.getRGB());
                } catch (Exception e) {
                    throw new RuntimeException("MiddleEarthMapGeneration.processHeightRegion : Failed to create color for the height [%s]".formatted(e));
                }
            }
        }

        if(cone != null) {
            raiseCones(cone, width, width);
            float[] apron = distanceFrom(liftable, width, width);
            for (int z = 0; z < width; z++) {
                for (int x = 0; x < width; x++) {
                    int i = z * width + x;
                    float t = Math.min(1f, apron[i] / PEAK_APRON);
                    float weight = t * t * (3 - 2 * t);
                    int lifted = Math.round(reds[i] + (cone[i] - reds[i]) * weight);
                    if(cone[i] > reds[i] && lifted > reds[i]) {
                        int rgb = newHeightRegion.getRGB(x, z);
                        newHeightRegion.setRGB(x, z, (rgb & 0xFF00FFFF) | (Math.min(255, lifted) << 16));
                    }
                }
            }
        }
        if(narrow != null) narrowRivers(newHeightRegion, narrow, wet, reds, width);
        return newHeightRegion;
    }

    private static Color getBaseImageHeightModifier(int x, int z, int imageX, int imageZ, int brushSize) {
        double iterationDivider = Math.pow(2, MiddleEarthMapConfigs.MAP_ITERATION);

        float posX = (float) (((imageX * MiddleEarthMapConfigs.REGION_SIZE) + x - brushSize) / iterationDivider);
        float posZ = (float) (((imageZ * MiddleEarthMapConfigs.REGION_SIZE) + z - brushSize) / iterationDivider);

        int baseX = (int) (posX);
        int baseZ = (int) (posZ);

        Color initialColor = getColorFromBaseMap(baseX, baseZ);
        Color rightColor = getColorFromBaseMap(baseX + 1, baseZ);
        Color bottomColor = getColorFromBaseMap(baseX, baseZ + 1);
        Color botRightColor = getColorFromBaseMap(baseX + 1, baseZ + 1);

        float weightX = posX - baseX;
        float weightZ = posZ - baseZ;

        Color interpolatedTopColor = interpolateColor(initialColor, rightColor, weightX);
        Color interpolatedBottomColor = interpolateColor(bottomColor, botRightColor, weightX);

        return interpolateColor(interpolatedTopColor, interpolatedBottomColor, weightZ);
    }

    private static Color getColorFromBaseMap(int x, int z){
        if(x < 0 || x >= MiddleEarthMapConfigs.REGION_SIZE || z < 0 || z >= MiddleEarthMapConfigs.REGION_SIZE) {
            x = 0; // default biome corner
            z = 0;
        }
        return new Color(baseHeightImage.getRGB(x, z));
    }

    private static Color interpolateColor(Color color1, Color color2, float weight) {
        weight = Math.abs(weight);
        float newWeight = 1.0f - weight;

        int red = (int)(newWeight * color1.getRed() + weight * color2.getRed());
        int green = (int)(newWeight * color1.getGreen() + weight * color2.getGreen());
        int blue = (int)(newWeight * color1.getBlue() + weight * color2.getBlue());

        try{
            return new Color(red, green, blue);
        } catch (Exception e){
            MiddleEarth.LOGGER.logError(e.getMessage());
            return color1;
        }
    }
}


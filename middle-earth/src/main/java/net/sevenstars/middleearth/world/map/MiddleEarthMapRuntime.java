package net.sevenstars.middleearth.world.map;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.utils.resources.FileUtils;
import net.sevenstars.middleearth.world.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.world.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.world.biomes.surface.SubBiomes;
import org.joml.Vector2i;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.IntStream;
import java.util.concurrent.atomic.AtomicInteger;

public class MiddleEarthMapRuntime {
    Map<Vector2i, MiddleEarthMapRegion> regions;
    HashMap<UUID, Vector2i> regionByUuids;


    private static MiddleEarthMapRuntime single_instance = null;

    // Map pixels, 32 blocks each
    private static final int HILL_FADE_DISTANCE = 3;

    // Share of the hills left at each map pixel, 0 to 255
    private byte[] hillStrength;
    private int mapWidth;
    private int mapHeight;
    private MiddleEarthMapUtils middleEarthMapUtils;

    private volatile int latestValidationTick = 0;
    private final AtomicInteger currentValidationBlockCount = new AtomicInteger();
    private final AtomicBoolean purging = new AtomicBoolean();

    public static synchronized MiddleEarthMapRuntime getInstance()
    {
        if (single_instance == null)
            single_instance = new MiddleEarthMapRuntime();

        return single_instance;
    }

    public MiddleEarthMapRuntime() {
        // filled from the world generation threads
        regions = new ConcurrentHashMap<>();
        regionByUuids = new HashMap<>();
        BufferedImage edgeImage = MiddleEarthMapGeneration.getEdgeHeightImage();
        if(edgeImage == null) {
            String path = MiddleEarthMapConfigs.BASE_HEIGHT_PATH + MiddleEarthMapConfigs.BASE_EDGE_IMAGE_NAME;
            BufferedImage image = FileUtils.getInstance().getRunImage(path);
            if(image != null){
                edgeImage = image;
            }
        }
        middleEarthMapUtils = MiddleEarthMapUtils.getInstance();
        loadHillStrength(edgeImage);
    }

    private void loadHillStrength(BufferedImage edgeImage) {
        BufferedImage map = FileUtils.getInstance().getResourceImage(MiddleEarthMapConfigs.INITIAL_IMAGE);
        mapWidth = map.getWidth();
        mapHeight = map.getHeight();
        int[] biomes = new int[mapWidth * mapHeight];
        hillStrength = new byte[biomes.length];
        IntStream.range(0, mapHeight).parallel().forEach(z -> {
            map.getRGB(0, z, mapWidth, 1, biomes, z * mapWidth, mapWidth);
            int[] edges = edgeImage == null ? new int[mapWidth] : edgeImage.getRGB(0, z, mapWidth, 1, null, 0, mapWidth);
            for(int x = 0; x < mapWidth; x++) {
                int sum = (edges[x] >> 16 & 255) + (edges[x] >> 8 & 255) + (edges[x] & 255);
                hillStrength[z * mapWidth + x] = (byte) Math.max(0, 255 - sum * 4);
            }
        });

        // The edge image compares biome colors, so borders between similar colors are missing in it
        int[] borders = IntStream.range(0, biomes.length).parallel().filter(i -> isHillBorder(biomes, i % mapWidth, i / mapWidth)).toArray();
        for(int i : borders) fadeHillsAround(i % mapWidth, i / mapWidth);
    }

    private boolean isHillBorder(int[] biomes, int x, int z) {
        int color = biomes[z * mapWidth + x];
        for(int z2 = Math.max(0, z - 1); z2 <= Math.min(mapHeight - 1, z + 1); z2++) {
            for(int x2 = Math.max(0, x - 1); x2 <= Math.min(mapWidth - 1, x + 1); x2++) {
                int color2 = biomes[z2 * mapWidth + x2];
                if(color2 != color && !SubBiomes.haveSameHills(MapBasedBiomePool.getBiomeByColor(color).getBiomeKey(),
                        MapBasedBiomePool.getBiomeByColor(color2).getBiomeKey())) return true;
            }
        }
        return false;
    }

    private void fadeHillsAround(int x, int z) {
        for(int z2 = Math.max(0, z - HILL_FADE_DISTANCE); z2 <= Math.min(mapHeight - 1, z + HILL_FADE_DISTANCE); z2++) {
            for(int x2 = Math.max(0, x - HILL_FADE_DISTANCE); x2 <= Math.min(mapWidth - 1, x + HILL_FADE_DISTANCE); x2++) {
                int strength = (int) (255 * Math.hypot(x2 - x, z2 - z) / HILL_FADE_DISTANCE);
                int i = z2 * mapWidth + x2;
                if(strength < (hillStrength[i] & 255)) hillStrength[i] = (byte) strength;
            }
        }
    }

    public MapBasedCustomBiome getBiome(int posX, int posZ) {
        if(!middleEarthMapUtils.isWorldCoordinateInBorder(posX, posZ)) return MapBasedBiomePool.defaultBiome;

        MiddleEarthMapRegion region = getRegionToUse(middleEarthMapUtils.getRegionByWorldCoordinate(posX, posZ));
        if(region == null) return MapBasedBiomePool.defaultBiome;

        return region.getBiome(getImageCoordinates(posX, posZ));
    }

    private final Color OUT_OF_BORDER_COLOR = new Color(35, 48, 55);
    public Color getHeight(int posX, int posZ) {
        if(!middleEarthMapUtils.isWorldCoordinateInBorder(posX, posZ)){
            return OUT_OF_BORDER_COLOR;
        }

        MiddleEarthMapRegion region = getRegionToUse(middleEarthMapUtils.getRegionByWorldCoordinate(posX, posZ));
        if(region == null) return OUT_OF_BORDER_COLOR;

        Vector2i coords = getImageCoordinates(posX, posZ);
        return region.getHeightColor(coords);
    }

    public float getEdge(int posX, int posZ) {
        if(!middleEarthMapUtils.isWorldCoordinateInBorder(posX, posZ)) return 0;

        float mapX = posX / middleEarthMapUtils.ratioX;
        float mapZ = posZ / middleEarthMapUtils.ratioZ;
        int x = (int) mapX;
        int z = (int) mapZ;
        float top = MathHelper.lerp(mapX - x, getHillStrength(x, z), getHillStrength(x + 1, z));
        float bottom = MathHelper.lerp(mapX - x, getHillStrength(x, z + 1), getHillStrength(x + 1, z + 1));
        return MathHelper.lerp(mapZ - z, top, bottom) / 255;
    }

    private int getHillStrength(int x, int z) {
        return hillStrength[Math.min(z, mapHeight - 1) * mapWidth + Math.min(x, mapWidth - 1)] & 255;
    }

    private Vector2i getImageCoordinates(int posX, int posZ){
        return new Vector2i(
            (int)((float)posX / MiddleEarthMapConfigs.PIXEL_WEIGHT % MiddleEarthMapConfigs.REGION_SIZE),
            (int)((float)posZ / MiddleEarthMapConfigs.PIXEL_WEIGHT % MiddleEarthMapConfigs.REGION_SIZE)
        );
    }

    private MiddleEarthMapRegion getRegionToUse(Vector2i regionCoordinate){
        purgeRegions();

        return regions.computeIfAbsent(regionCoordinate, MiddleEarthMapRegion::new);
    }

    private void purgeRegions() {
        // Block delay
        if(currentValidationBlockCount.incrementAndGet() < MiddleEarthMapConfigs.BIOME_VALIDATION_BLOCK_DELAY) return;
        currentValidationBlockCount.set(0);

        // Tick delay
        int serverTick = middleEarthMapUtils.getTick();
        // The runtime outlives the world, and the next world starts again at tick 0
        if(Math.abs(serverTick - latestValidationTick) < MiddleEarthMapConfigs.BIOME_VALIDATION_TICK_DELAY) return;
        // several world generation threads can get here at once, only one of them purges
        if(!purging.compareAndSet(false, true)) return;

        try{
            latestValidationTick = serverTick;

            // Create purge array
            List<Vector2i> toPurge = new ArrayList<>();
            List<Vector2i> playerCoordinates = new ArrayList<>();
            // the player list belongs to the server thread, so copy it before reading
            for(ServerPlayerEntity player : new ArrayList<>(middleEarthMapUtils.getPlayers())){
                if(player == null) continue;
                playerCoordinates.add(new Vector2i(player.getBlockX(), player.getBlockZ()));
            }

            regions.forEach((key, value) -> {
                boolean hasPlayerInRange = false;
                for(Vector2i coordinate : playerCoordinates){
                    if(value.isInRange(coordinate)){
                        hasPlayerInRange = true;
                        break;
                    }
                }
                if(!hasPlayerInRange)
                    toPurge.add(key);
            });

            // Purging
            //MiddleEarth.LOGGER.logDebugMsg("Purging [%s/%s] regions (tick : %s)".formatted(toPurge.size(), regions.size(), serverTick));
            for (Vector2i region : toPurge){
                regions.remove(region);
            }
        } catch(Exception exception){
            MiddleEarth.LOGGER.logError("%s : %s".formatted(toString(), exception.getMessage()));
        } finally {
            purging.set(false);
        }
    }
}

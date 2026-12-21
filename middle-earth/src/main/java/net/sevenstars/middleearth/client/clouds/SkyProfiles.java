package net.sevenstars.middleearth.client.clouds;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.weather.SkyData;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The client's cloud skies (see SkyData) and a per-map-pixel index of which sky stands over it, built from the
 * bundled biome map (32 blocks a pixel). The server's table wins; until it arrives, or on a server without it, the
 * resource-pack or built-in files are used.
 */
@Environment(EnvType.CLIENT)
public final class SkyProfiles {
    public static final int BLOCKS_PER_PIXEL = 32;
    private static final Identifier MAP = Identifier.of(MiddleEarth.MOD_ID, "textures/map.png");

    public static volatile List<SkyData.Profile> PROFILES_BY_INDEX = List.of();
    public static volatile int defaultIndex = 0;
    public static volatile int oceanIndex = 0;
    public static volatile byte[] pixels; // sky index per map pixel, -1 for no sky of its own
    public static volatile byte[] peaks; // map height of peaks biomes per pixel, 0 elsewhere
    public static volatile int width, height;

    private static volatile SkyData.Table fromServer;
    private static volatile SkyData.Table fallback;
    private static volatile boolean loaded;
    private static volatile int version;

    private SkyProfiles() {
    }

    /** reads the fallback files and builds the map; called once, off the render thread */
    public static void load(ResourceManager manager) {
        List<SkyData.Rule> rules = SkyData.readPack(manager);
        if (rules == null || rules.isEmpty()) rules = SkyData.readBundled();
        var handler = MinecraftClient.getInstance().getNetworkHandler();
        fallback = SkyData.resolve(rules, handler != null ? handler.getRegistryManager() : null);
        loaded = true;
        rebuild(manager);
    }

    /** the server's table, or null on leaving it */
    public static void setServer(SkyData.Table table) {
        SkyData.Table before = fromServer != null ? fromServer : fallback;
        fromServer = table;
        if (java.util.Objects.equals(before, table != null ? table : fallback)) return;
        if (!loaded) return;
        ResourceManager manager = MinecraftClient.getInstance().getResourceManager();
        CompletableFuture.runAsync(() -> rebuild(manager));
    }

    /** bumped each time the skies or the map change */
    public static int version() {
        return version;
    }

    /** the sky at an index, or null for none */
    public static SkyData.Profile profile(int index) {
        List<SkyData.Profile> list = PROFILES_BY_INDEX;
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    private static synchronized void rebuild(ResourceManager manager) {
        SkyData.Table table = fromServer != null ? fromServer : fallback;
        if (table == null) return;
        try (InputStream in = manager.open(MAP)) {
            BufferedImage map = ImageIO.read(in);
            int w = map.getWidth(), h = map.getHeight();
            int[] rgb = map.getRGB(0, 0, w, h, null, 0, w);
            byte[] index = new byte[rgb.length];
            byte[] peak = new byte[rgb.length];
            Int2IntOpenHashMap byColor = new Int2IntOpenHashMap();
            byColor.defaultReturnValue(-1);
            int lastColor = -1, last = 0;
            for (int i = 0; i < rgb.length; i++) {
                int color = rgb[i] & 0xFFFFFF;
                int known;
                if (color == lastColor) known = last;
                else {
                    known = byColor.get(color);
                    if (known == -1) {
                        known = classify(color, table);
                        byColor.put(color, known);
                    }
                    lastColor = color;
                    last = known;
                }
                index[i] = (byte) (known & 0xFF);
                peak[i] = (byte) (known >> 8);
            }
            width = w;
            height = h;
            peaks = peak;
            pixels = index;
        } catch (Exception e) {
            MiddleEarth.LOGGER.logError("Couldn't read the biome map for the cloud skies", e);
            pixels = null;
        }
        PROFILES_BY_INDEX = table.profiles();
        defaultIndex = table.defaultIndex();
        oceanIndex = table.offMapIndex();
        version++;
    }

    // sky index in the low byte, peak height above it
    private static int classify(int color, SkyData.Table table) {
        MapBasedCustomBiome biome = MapBasedBiomePool.getBiomeByColor(0xFF000000 | color);
        if (biome == null || biome.getBiomeKey() == null) return table.defaultIndex() & 0xFF;
        Identifier id = biome.getBiomeKey().getValue();
        int peak = table.peaks().contains(id) ? Math.min(255, Math.max(0, biome.getHeight())) : 0;
        return (table.skyOf(id) & 0xFF) | peak << 8;
    }

    /** Map height of a peaks biome at a world position, 0 elsewhere. */
    public static int peakAt(int worldX, int worldZ) {
        byte[] p = peaks;
        if (p == null) return 0;
        int x = Math.floorDiv(worldX, BLOCKS_PER_PIXEL), z = Math.floorDiv(worldZ, BLOCKS_PER_PIXEL);
        if (x < 0 || z < 0 || x >= width || z >= height) return 0;
        return p[z * width + x] & 0xFF;
    }

    /** Sky index at a world position, -1 where it borrows its neighbours' sky. */
    public static int at(int worldX, int worldZ) {
        byte[] p = pixels;
        if (p == null) return defaultIndex;
        int x = Math.floorDiv(worldX, BLOCKS_PER_PIXEL), z = Math.floorDiv(worldZ, BLOCKS_PER_PIXEL);
        if (x < 0 || z < 0 || x >= width || z >= height) return oceanIndex;
        return p[z * width + x];
    }
}

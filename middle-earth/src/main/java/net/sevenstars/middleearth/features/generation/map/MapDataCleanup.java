package net.sevenstars.middleearth.features.generation.map;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Removes map data baked by other versions of the mod from data/me at startup: each bake (images, relief, region
 * cache) can take gigabytes and is never read again once the data version changes. Only folders named like a bake
 * ("<mod version>-<mc version>-<suffix>") that hold bake content are removed, never the current one and never
 * anything else under data/me. Skipped in development, where several bakes are kept side by side, and with
 * -Dmiddleearth.keepOldMapData=true.
 */
final class MapDataCleanup {
    private static final Logger LOGGER = LoggerFactory.getLogger("middle-earth/map");
    private static final Pattern BAKE_NAME = Pattern.compile("\\d+\\.\\d+\\.\\d+-\\d+\\.\\d+(\\.\\d+)?-[A-Za-z0-9._-]+");
    private static final String[] BAKE_CONTENT = {"biomes", "heights", "relief", "regioncache"};

    private MapDataCleanup() {
    }

    static void deleteStale() {
        if (Boolean.getBoolean("middleearth.keepOldMapData")) return;
        try {
            if (FabricLoader.getInstance().isDevelopmentEnvironment()) return;
        } catch (Throwable notUnderFabric) {
            return;
        }
        Path root = Path.of(MiddleEarthMapConfigs.MOD_DATA_MOD_ROOT);
        if (!Files.isDirectory(root)) return;
        try (DirectoryStream<Path> dirs = Files.newDirectoryStream(root, Files::isDirectory)) {
            for (Path dir : dirs) {
                String name = dir.getFileName().toString();
                if (name.equals(MiddleEarthMapConfigs.MAP_DATA_VERSION) || !BAKE_NAME.matcher(name).matches() || !holdsBake(dir)) continue;
                long[] freed = {0};
                int left = delete(dir, freed);
                if (left == 0) LOGGER.info("Deleted old Middle-earth map data {} ({} MB)", dir, freed[0] >> 20);
                else LOGGER.warn("Deleted part of old Middle-earth map data {} ({} MB); {} files are in use and stay until next launch", dir, freed[0] >> 20, left);
            }
        } catch (IOException e) {
            LOGGER.warn("Couldn't look for old Middle-earth map data in {}", root, e);
        }
    }

    private static boolean holdsBake(Path dir) {
        for (String sub : BAKE_CONTENT) if (Files.isDirectory(dir.resolve(sub))) return true;
        return false;
    }

    // deepest first; a file another process still maps (Windows) is left and counted
    private static int delete(Path dir, long[] freed) throws IOException {
        int left = 0;
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(java.util.Comparator.reverseOrder()).toList()) {
                try {
                    long size = Files.isRegularFile(p) ? Files.size(p) : 0;
                    Files.delete(p);
                    freed[0] += size;
                } catch (IOException e) {
                    left++;
                }
            }
        }
        return left;
    }
}

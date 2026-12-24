package net.sevenstars.middleearth.perf;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Properties;

/**
 * Server performance switches from config/middle-earth/performance.properties. A -Dmiddleearth.<key> flag beats the
 * file, and the file beats the default. Read by the perf mixin plugin before the game loads, so it uses only the JDK
 * and Fabric Loader. Missing keys are appended to the file with their defaults.
 */
public final class PerfSettings {
    private record Key(String name, String value, String comment) {
    }

    // every key is read once at startup, so all of them need a restart
    private static final List<Key> KEYS = List.of(
            new Key("perf", "true", "Master switch for all server performance changes below"),
            new Key("parallelGen", "true", "Generate Middle-earth chunks on several threads (off with C2ME or Moonrise)"),
            new Key("readOffThread", "true", "Read chunks from disk off the main thread"),
            new Key("tickPerf", "true", "Master switch for the tick-time savings below"),
            new Key("trackerRange", "true", "Faster entity tracking range checks"),
            new Key("iceSkip", "true", "Skip ice and snow checks where it can't freeze or snow"),
            new Key("spawnGrid", "true", "Faster choice of the chunks mobs may spawn in"),
            new Key("waypointLists", "true", "Cheaper locator bar updates"),
            new Key("activationRange", "true", "Slow down idle mobs far from players"),
            new Key("collidableSet", "true", "Track pushable entities in a set instead of scanning"),
            new Key("randomTickMap", "true", "Random ticks only visit blocks that use them"),
            new Key("lightLayers", "true", "Store light layers that are one value throughout compactly"),
            new Key("frontierWait", "true", "Block entities at the edge of new terrain don't wait for unfinished chunks"),
            new Key("netPerf", "true", "Send less network traffic in crowds"),
            new Key("lightSnapshot", "true", "Light updates copy only the sections that changed"),
            new Key("lookahead", "true", "Start generating chunks ahead of moving players"),
            new Key("saveHandoff", "true", "Hand chunk saves to the disk thread only once packed"),
            new Key("maxSavesInFlight", "256", "Most chunk saves queued at once"),
            new Key("chunkLoadSlots", "auto", "Player chunk requests loading at once; auto is two per CPU thread"),
            new Key("coldSaves", "false", "Pack Middle-earth regions nobody has visited for a while into smaller files while the server is idle (no block changes)"),
            new Key("coldAfterHours", "72", "Hours since a region was last saved before it may be packed"),
            new Key("coldKeepRegions", "2", "Regions (512 blocks each) around every player that are never packed"),
            new Key("pregenMaxPlayers", "20", "Pre-generation waits while more players than this are online (dedicated servers)"),
            new Key("pregenMaxTickMs", "40", "Pre-generation starts no new chunks while ticks average longer than this"),
            new Key("pregenFullSpeedWhenEmpty", "true", "Pre-generate at full speed while nobody is online"),
            new Key("cpuAllocator", "watch", "One budget of worker cores shared by all background work: watch reports what it would do, on makes server work (world generation, chunk saves, cold packing) follow it, off turns it off"),
            new Key("cpuReserve", "-1", "Cores kept free for the main threads and the system; -1 picks automatically"),
            new Key("memory", "adaptive", "adaptive lets the Java heap shrink back to what the server uses while it is quiet and grow freely under load; fixed leaves the launcher's memory settings alone"));

    private static Properties file;

    private PerfSettings() {
    }

    public static String get(String name, String def) {
        String dev = System.getProperty("middleearth." + name);
        if (dev != null) return dev.trim();
        String v = file().getProperty(name);
        return v == null ? def : v.trim();
    }

    public static boolean flag(String name, boolean def) {
        String v = get(name, null);
        return v == null ? def : Boolean.parseBoolean(v);
    }

    public static int number(String name, int def) {
        String v = get(name, null);
        if (v == null) return def;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static synchronized Properties file() {
        if (file != null) return file;
        Properties p = new Properties();
        Path path = FabricLoader.getInstance().getConfigDir().resolve("middle-earth").resolve("performance.properties");
        try {
            boolean exists = Files.isRegularFile(path);
            if (exists) {
                try (Reader in = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    p.load(in);
                }
            }
            StringBuilder missing = new StringBuilder();
            if (!exists) missing.append("# Middle-earth server performance switches. A -Dmiddleearth.<key> flag overrides this file.\n")
                    .append("# Every key needs a restart.\n");
            for (Key k : KEYS) {
                if (!p.containsKey(k.name)) missing.append("\n# ").append(k.comment).append('\n').append(k.name).append('=').append(k.value).append('\n');
            }
            if (!exists || missing.length() > 0) {
                Files.createDirectories(path.getParent());
                try (Writer out = Files.newBufferedWriter(path, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                    out.write(missing.toString());
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("[middle-earth] can't use " + path + ": " + e);
        }
        file = p;
        return p;
    }
}

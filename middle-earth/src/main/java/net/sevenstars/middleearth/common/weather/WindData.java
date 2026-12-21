package net.sevenstars.middleearth.common.weather;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Wind zones and pressure patterns from datapacks, read and synced like ClimateData (it carries them in its payload).
 * data/<namespace>/middle-earth/wind/*.json, one zone a file:
 *   x, z, radius (blocks; or [east-west, north-south]), blend (blocks past the radius over which it fades out),
 *   from (compass degrees the wind blows from: 0 north, 90 east, 180 south, 270 west), variability (degrees it veers
 *   and backs either way), strength (1 = ordinary westerlies), season_shift (blocks it moves north in summer and south
 *   in winter). default: true makes a zone with no area that blows wherever no other zone does.
 * data/<namespace>/middle-earth/pressure/*.json, one pattern a file: type "low" or "high", the same area keys, and
 *   rate (how often systems are born there, 1 = normal), track_from (compass degrees they come from; left out, they
 *   go with the prevailing wind), speed, size, depth and life (each 1 = normal). steady: true parks one system at x, z
 *   all the time; default: true makes the pattern born wherever no other pattern of its type is.
 */
public final class WindData {
    public static final String WIND_FOLDER = "middle-earth/wind", PRESSURE_FOLDER = "middle-earth/pressure";

    /** a place on the map: centre, radii, fade; isDefault areas cover everything the others don't */
    public record Area(boolean isDefault, double x, double z, double rx, double rz, double blend, double seasonShift) {
        /** 0..1 how far inside the area a point is, the area moved north by `summer` (-1 winter .. 1 summer) */
        public double weight(double px, double pz, double summer) {
            if (isDefault) return 0;
            double cz = z - seasonShift * summer;
            double ex = (px - x) / rx, ez = (pz - cz) / rz;
            double e = Math.sqrt(ex * ex + ez * ez);
            if (e <= 1) return 1;
            double out = (e - 1) * Math.min(rx, rz);
            double t = Math.min(1, out / Math.max(1, blend));
            return 1 - t * t * (3 - 2 * t);
        }
    }

    /** dirX/dirZ: unit direction the wind blows toward; variability in radians */
    public record Zone(Area area, double dirX, double dirZ, double variability, double strength) {
    }

    /** trackX/trackZ: unit direction of travel, or NaN to follow the prevailing wind */
    public record Pattern(boolean low, Area area, boolean steady, double rate, double trackX, double trackZ,
                          double speed, double size, double depth, double life) {
    }

    public record Table(List<Zone> zones, List<Pattern> patterns) {
    }

    // only if no wind file can be read: today's westerlies everywhere, ordinary lows and highs everywhere
    private static final Table FALLBACK = new Table(
            List.of(new Zone(new Area(true, 0, 0, 1, 1, 1, 0), WeatherFronts.DIR_X, WeatherFronts.DIR_Z, Math.toRadians(50), 1)),
            List.of(new Pattern(true, new Area(true, 0, 0, 1, 1, 1, 0), false, 1, Double.NaN, Double.NaN, 1, 1, 1, 1),
                    new Pattern(false, new Area(true, 0, 0, 1, 1, 1, 0), false, 1, Double.NaN, Double.NaN, 1, 1, 1, 1)));

    private static volatile Table table = bundled();

    private WindData() {
    }

    public static Table table() {
        return table;
    }

    /** server data reload; a folder whose files all fail falls back to the mod's own */
    public static void load(ResourceManager manager) {
        List<Zone> zones = readPack(manager, WIND_FOLDER, WindData::parseZone);
        List<Pattern> patterns = readPack(manager, PRESSURE_FOLDER, WindData::parsePattern);
        Table b = zones == null || patterns == null ? bundled() : null;
        apply(complete(new Table(zones != null ? zones : b.zones(), patterns != null ? patterns : b.patterns())));
    }

    public static void apply(Table t) {
        if (t.equals(table)) return;
        table = t;
        Wind.clearCache();
    }

    public static Table bundled() {
        return complete(new Table(readBundled(WIND_FOLDER, WindData::parseZone), readBundled(PRESSURE_FOLDER, WindData::parsePattern)));
    }

    // with no zones at all, the fallback westerlies; with no patterns at all, the fallback lows and highs
    private static Table complete(Table t) {
        return new Table(List.copyOf(t.zones().isEmpty() ? FALLBACK.zones() : t.zones()),
                List.copyOf(t.patterns().isEmpty() ? FALLBACK.patterns() : t.patterns()));
    }

    private static Area area(JsonObject o) {
        if (o.has("default") && o.get("default").getAsBoolean()) return new Area(true, 0, 0, 1, 1, 1, 0);
        double rx, rz;
        JsonElement r = o.get("radius");
        if (r.isJsonArray()) {
            rx = r.getAsJsonArray().get(0).getAsDouble();
            rz = r.getAsJsonArray().get(1).getAsDouble();
        } else rx = rz = r.getAsDouble();
        if (rx <= 0 || rz <= 0) throw new IllegalArgumentException("radius must be above 0");
        return new Area(false, o.get("x").getAsDouble(), o.get("z").getAsDouble(), rx, rz,
                num(o, "blend", Math.min(rx, rz) * 0.5), num(o, "season_shift", 6000));
    }

    // compass bearing the wind comes from -> unit direction it blows toward (x east, z south)
    private static double[] toward(double fromDegrees) {
        double b = Math.toRadians(fromDegrees);
        return new double[]{-Math.sin(b), Math.cos(b)};
    }

    private static Zone parseZone(JsonElement e) {
        JsonObject o = e.getAsJsonObject();
        double[] d = toward(o.get("from").getAsDouble());
        return new Zone(area(o), d[0], d[1], Math.toRadians(Math.max(0, Math.min(180, num(o, "variability", 50)))),
                Math.max(0, num(o, "strength", 1)));
    }

    private static Pattern parsePattern(JsonElement e) {
        JsonObject o = e.getAsJsonObject();
        String type = o.get("type").getAsString();
        if (!type.equals("low") && !type.equals("high")) throw new IllegalArgumentException("type must be low or high");
        double[] d = o.has("track_from") ? toward(o.get("track_from").getAsDouble()) : new double[]{Double.NaN, Double.NaN};
        boolean steady = o.has("steady") && o.get("steady").getAsBoolean();
        Area a = area(o);
        if (steady && a.isDefault()) throw new IllegalArgumentException("a steady system needs x, z and radius");
        return new Pattern(type.equals("low"), a, steady, Math.max(0, num(o, "rate", 1)), d[0], d[1],
                Math.max(0, Math.min(3, num(o, "speed", 1))), Math.max(0.2, Math.min(3, num(o, "size", 1))),
                Math.max(0, Math.min(3, num(o, "depth", 1))), Math.max(0.2, Math.min(4, num(o, "life", 1))));
    }

    private static double num(JsonObject o, String key, double fallback) {
        return o.has(key) ? o.get(key).getAsDouble() : fallback;
    }

    // null when the folder has files but none could be read
    private static <T> List<T> readPack(ResourceManager manager, String folder, Function<JsonElement, T> parser) {
        List<T> out = new ArrayList<>();
        var files = new TreeMap<>(manager.findResources(folder, id -> id.getPath().endsWith(".json")));
        for (Map.Entry<Identifier, Resource> file : files.entrySet()) {
            try (Reader reader = file.getValue().getReader()) {
                out.add(parser.apply(JsonParser.parseReader(reader)));
            } catch (Exception ex) {
                MiddleEarth.LOGGER.logWarn("Couldn't read " + file.getKey() + ": " + ex);
            }
        }
        return out.isEmpty() && !files.isEmpty() ? null : out;
    }

    private static <T> List<T> readBundled(String folder, Function<JsonElement, T> parser) {
        List<T> out = new ArrayList<>();
        try {
            Path dir = FabricLoader.getInstance().getModContainer(MiddleEarth.MOD_ID)
                    .flatMap(c -> c.findPath("data/" + MiddleEarth.MOD_ID + "/" + folder)).orElse(null);
            if (dir == null) return out;
            List<Path> files;
            try (Stream<Path> s = Files.list(dir)) {
                files = s.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList();
            }
            for (Path p : files) {
                try (Reader reader = Files.newBufferedReader(p)) {
                    out.add(parser.apply(JsonParser.parseReader(reader)));
                } catch (Exception ex) {
                    MiddleEarth.LOGGER.logWarn("Couldn't read " + p + ": " + ex);
                }
            }
        } catch (Exception ex) {
            MiddleEarth.LOGGER.logWarn("Couldn't read the built-in " + folder + " files: " + ex);
        }
        return out;
    }

    static void write(RegistryByteBuf buf, Table t) {
        buf.writeVarInt(t.zones().size());
        for (Zone z : t.zones()) {
            writeArea(buf, z.area());
            buf.writeDouble(z.dirX());
            buf.writeDouble(z.dirZ());
            buf.writeDouble(z.variability());
            buf.writeDouble(z.strength());
        }
        buf.writeVarInt(t.patterns().size());
        for (Pattern p : t.patterns()) {
            buf.writeBoolean(p.low());
            writeArea(buf, p.area());
            buf.writeBoolean(p.steady());
            for (double v : new double[]{p.rate(), p.trackX(), p.trackZ(), p.speed(), p.size(), p.depth(), p.life()}) buf.writeDouble(v);
        }
    }

    static Table read(RegistryByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 256);
        List<Zone> zones = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            zones.add(new Zone(readArea(buf), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        int m = Math.min(buf.readVarInt(), 256);
        List<Pattern> patterns = new ArrayList<>(m);
        for (int i = 0; i < m; i++) {
            boolean low = buf.readBoolean();
            Area a = readArea(buf);
            boolean steady = buf.readBoolean();
            double[] v = new double[7];
            for (int k = 0; k < v.length; k++) v[k] = buf.readDouble();
            patterns.add(new Pattern(low, a, steady, v[0], v[1], v[2], v[3], v[4], v[5], v[6]));
        }
        return complete(new Table(zones, patterns));
    }

    private static void writeArea(RegistryByteBuf buf, Area a) {
        buf.writeBoolean(a.isDefault());
        for (double v : new double[]{a.x(), a.z(), a.rx(), a.rz(), a.blend(), a.seasonShift()}) buf.writeDouble(v);
    }

    private static Area readArea(RegistryByteBuf buf) {
        boolean def = buf.readBoolean();
        return new Area(def, buf.readDouble(), buf.readDouble(), Math.max(1, buf.readDouble()), Math.max(1, buf.readDouble()),
                buf.readDouble(), buf.readDouble());
    }
}

package net.sevenstars.middleearth.common.weather;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.WeatherConfigME;
import net.sevenstars.middleearth.features.generation.chunkgen.Snowline;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Climate data from datapacks.
 * data/<namespace>/middle-earth/climate/*.json: each file lists biomes (ids or #tags) and any of temperature_offset,
 * day_night_swing, sea_air, ash_land, never_freezes, sea, desert, dust_storms, snow_line, snow_lift. A biome named in
 * several files takes each field from the last file that sets it, in file id order. Unlisted biomes get offset 0 and
 * swing 5 and nothing else.
 * data/<namespace>/middle-earth/latitude/*.json: the sea-level mean temperature against z; the last file wins.
 * The server sends all of it, with the weather config and the wind data (WindData), to each player, since the client
 * draws clouds, snow, wind and far terrain from the same climate. Until then, and as the server's fallback, the mod's
 * own files are read from the jar.
 */
public final class ClimateData {
    public static final String FOLDER = "middle-earth/climate", LATITUDE_FOLDER = "middle-earth/latitude";

    /** a range's snow line raised by how far the relief lifted it at each z, blending into a fixed line to the north */
    public record Lift(float[] z, float[] blocks, float northLine, float northFromZ, float northToZ) {
        public float at(int pz) {
            if (pz <= z[0]) return blocks[0];
            for (int i = 1; i < z.length; i++) {
                if (pz <= z[i]) return blocks[i - 1] + (blocks[i] - blocks[i - 1]) * (pz - z[i - 1]) / (z[i] - z[i - 1]);
            }
            return 0;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Lift l && Arrays.equals(z, l.z) && Arrays.equals(blocks, l.blocks) && northLine == l.northLine
                    && northFromZ == l.northFromZ && northToZ == l.northToZ;
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(z) * 31 + Arrays.hashCode(blocks);
        }
    }

    /**
     * offset and swing in °C; seaAir 1 full western sea mildness, -1 never; sea counts toward distance from the sea;
     * desert for desert weather, dustStorms where storms rise; snowLine a fixed lasting-snow y (NaN for none)
     */
    public record Entry(float offset, float swing, float seaAir, boolean ashLand, boolean neverFreezes, boolean sea,
                        boolean desert, boolean dustStorms, float snowLine, Lift snowLift) {
    }

    public static final Entry DEFAULT = new Entry(0, 5, 0, false, false, false, false, false, Float.NaN, null);

    /** sea-level mean °C at each z (north is low z), and where winters turn milder toward the south */
    public record Latitude(double[] z, double[] temperature, double mildFromZ, double mildToZ) {
        @Override
        public boolean equals(Object o) {
            return o instanceof Latitude l && Arrays.equals(z, l.z) && Arrays.equals(temperature, l.temperature)
                    && mildFromZ == l.mildFromZ && mildToZ == l.mildToZ;
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(z) * 31 + Arrays.hashCode(temperature);
        }
    }

    // only if no latitude file can be read at all
    private static final Latitude FLAT = new Latitude(new double[]{0}, new double[]{10}, 1e9, 1e9 + 1);

    private record Rule(List<Identifier> ids, List<TagKey<Biome>> tags, Float offset, Float swing, Float seaAir,
                        Boolean ashLand, Boolean neverFreezes, Boolean sea, Boolean desert, Boolean dustStorms,
                        Float snowLine, Lift snowLift) {
        Entry apply(Entry e) {
            return new Entry(or(offset, e.offset()), or(swing, e.swing()), or(seaAir, e.seaAir()), or(ashLand, e.ashLand()),
                    or(neverFreezes, e.neverFreezes()), or(sea, e.sea()), or(desert, e.desert()), or(dustStorms, e.dustStorms()),
                    or(snowLine, e.snowLine()), or(snowLift, e.snowLift()));
        }

        private static <T> T or(T value, T fallback) {
            return value != null ? value : fallback;
        }
    }

    private static volatile List<Rule> rules;
    private static volatile Map<Identifier, Entry> table;
    private static volatile Latitude latitude;
    private static volatile int version;

    static {
        rules = readBundled(FOLDER, ClimateData::parse);
        table = resolve(rules, null);
        latitude = bundledLatitude();
    }

    private ClimateData() {
    }

    public static Entry of(RegistryKey<Biome> key) {
        return key == null ? DEFAULT : table.getOrDefault(key.getValue(), DEFAULT);
    }

    public static Latitude latitude() {
        return latitude;
    }

    /** bumped whenever the climate or the weather config changes, for caches outside the weather code */
    public static int version() {
        return version;
    }

    /** server data reload; if every file in a folder fails, that folder falls back to the mod's own files */
    public static void load(ResourceManager manager) {
        List<Rule> loaded = readPack(manager, FOLDER, ClimateData::parse);
        if (loaded == null) loaded = readBundled(FOLDER, ClimateData::parse);
        List<Latitude> lat = readPack(manager, LATITUDE_FOLDER, ClimateData::parseLatitude);
        rules = List.copyOf(loaded);
        apply(resolve(rules, null), lat == null || lat.isEmpty() ? bundledLatitude() : lat.getLast());
        WindData.load(manager);
    }

    /** resolves #tag entries against the live biome registry; call once the server's registries are bound */
    public static void bindTags(DynamicRegistryManager registries) {
        apply(resolve(rules, registries), latitude);
    }

    /** takes a new table and latitude, dropping every cache built on the old ones if anything changed */
    public static void apply(Map<Identifier, Entry> t, Latitude lat) {
        if (t.equals(table) && lat.equals(latitude)) return;
        table = Map.copyOf(t);
        latitude = lat;
        Climate.clearSea();
        clearCaches();
    }

    /** the weather config changed: drop caches and send the new values to every player */
    public static void settingsChanged() {
        clearCaches();
        syncAll(WeatherSetup.server());
    }

    public static void clearCaches() {
        Climate.clearCaches();
        Snowline.clearCache();
        DustStorms.clearCache();
        Wind.clearCache();
        version++;
    }

    public static void syncAll(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) send(p);
    }

    public static void send(ServerPlayerEntity player) {
        if (ServerPlayNetworking.canSend(player, Payload.ID)) {
            ServerPlayNetworking.send(player, new Payload(WeatherConfigME.toArray(), table, latitude, WindData.table()));
        }
    }

    /** the client takes the server's values */
    public static void receive(Payload p) {
        boolean settings = !Arrays.equals(p.settings(), WeatherConfigME.toArray());
        WeatherConfigME.fromArray(p.settings());
        apply(p.climate(), p.latitude());
        WindData.apply(p.wind());
        if (settings) clearCaches();
    }

    /** the client is leaving a server: back to its own config file and the mod's own files */
    public static void resetClient() {
        WeatherConfigME.reload();
        apply(resolve(readBundled(FOLDER, ClimateData::parse), null), bundledLatitude());
        WindData.apply(WindData.bundled());
    }

    private static Map<Identifier, Entry> resolve(List<Rule> rs, DynamicRegistryManager registries) {
        Map<Identifier, Entry> out = new HashMap<>();
        List<RegistryEntry.Reference<Biome>> biomes = registries == null ? List.of()
                : registries.getOptional(RegistryKeys.BIOME).map(r -> r.streamEntries().toList()).orElse(List.of());
        for (Rule r : rs) {
            for (Identifier id : r.ids()) out.put(id, r.apply(out.getOrDefault(id, DEFAULT)));
            if (r.tags().isEmpty()) continue;
            for (RegistryEntry.Reference<Biome> b : biomes) {
                if (r.tags().stream().noneMatch(b::isIn)) continue;
                Identifier id = b.registryKey().getValue();
                out.put(id, r.apply(out.getOrDefault(id, DEFAULT)));
            }
        }
        return out;
    }

    private static Rule parse(JsonElement element) {
        JsonObject json = element.getAsJsonObject();
        List<Identifier> ids = new ArrayList<>();
        List<TagKey<Biome>> tags = new ArrayList<>();
        for (JsonElement b : json.getAsJsonArray("biomes")) {
            String s = b.getAsString();
            if (s.startsWith("#")) tags.add(TagKey.of(RegistryKeys.BIOME, Identifier.of(s.substring(1))));
            else ids.add(Identifier.of(s));
        }
        Lift lift = null;
        if (json.has("snow_lift")) {
            JsonObject l = json.getAsJsonObject("snow_lift");
            float[] z = floats(l.getAsJsonArray("z")), blocks = floats(l.getAsJsonArray("blocks"));
            float[] blend = floats(l.getAsJsonArray("north_blend_z"));
            if (z.length == 0 || z.length != blocks.length || blend.length != 2 || blend[1] <= blend[0]) {
                throw new IllegalArgumentException("snow_lift needs matching z and blocks lists and two rising north_blend_z values");
            }
            lift = new Lift(z, blocks, l.get("north_snow_line").getAsFloat(), blend[0], blend[1]);
        }
        return new Rule(List.copyOf(ids), List.copyOf(tags), num(json, "temperature_offset"), num(json, "day_night_swing"),
                num(json, "sea_air"), flag(json, "ash_land"), flag(json, "never_freezes"), flag(json, "sea"),
                flag(json, "desert"), flag(json, "dust_storms"), num(json, "snow_line"), lift);
    }

    private static Latitude parseLatitude(JsonElement element) {
        JsonObject json = element.getAsJsonObject();
        double[] z = doubles(json.getAsJsonArray("z")), t = doubles(json.getAsJsonArray("temperature"));
        if (z.length == 0 || z.length != t.length) throw new IllegalArgumentException("z and temperature must be the same length");
        for (int i = 1; i < z.length; i++) if (z[i] <= z[i - 1]) throw new IllegalArgumentException("z must rise");
        double from = json.get("mild_winters_from_z").getAsDouble(), to = json.get("mild_winters_to_z").getAsDouble();
        if (to <= from) throw new IllegalArgumentException("mild_winters_to_z must be past mild_winters_from_z");
        return new Latitude(z, t, from, to);
    }

    private static float[] floats(JsonArray a) {
        float[] out = new float[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsFloat();
        return out;
    }

    private static double[] doubles(JsonArray a) {
        double[] out = new double[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsDouble();
        return out;
    }

    private static Float num(JsonObject json, String key) {
        return json.has(key) ? json.get(key).getAsFloat() : null;
    }

    private static Boolean flag(JsonObject json, String key) {
        return json.has(key) ? json.get(key).getAsBoolean() : null;
    }

    // null when the folder has files but none could be read
    private static <T> List<T> readPack(ResourceManager manager, String folder, Function<JsonElement, T> parser) {
        List<T> out = new ArrayList<>();
        var files = new TreeMap<>(manager.findResources(folder, id -> id.getPath().endsWith(".json")));
        for (Map.Entry<Identifier, Resource> file : files.entrySet()) {
            try (Reader reader = file.getValue().getReader()) {
                out.add(parser.apply(JsonParser.parseReader(reader)));
            } catch (Exception e) {
                MiddleEarth.LOGGER.logWarn("Couldn't read " + file.getKey() + ": " + e);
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
                } catch (Exception e) {
                    MiddleEarth.LOGGER.logWarn("Couldn't read " + p + ": " + e);
                }
            }
        } catch (Exception e) {
            MiddleEarth.LOGGER.logWarn("Couldn't read the built-in " + folder + " files: " + e);
        }
        return out;
    }

    private static Latitude bundledLatitude() {
        List<Latitude> l = readBundled(LATITUDE_FOLDER, ClimateData::parseLatitude);
        if (l.isEmpty()) {
            MiddleEarth.LOGGER.logWarn("No latitude climate file could be read; using a flat 10 °C");
            return FLAT;
        }
        return l.getLast();
    }

    /** the weather config, the resolved climate table, the latitude curve and the wind data, sent on join and after a reload */
    public record Payload(double[] settings, Map<Identifier, Entry> climate, Latitude latitude, WindData.Table wind) implements CustomPayload {
        public static final Id<Payload> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "climate"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.of(Payload::write, Payload::read);

        private void write(RegistryByteBuf buf) {
            doubles(buf, settings);
            doubles(buf, latitude.z());
            doubles(buf, latitude.temperature());
            buf.writeDouble(latitude.mildFromZ());
            buf.writeDouble(latitude.mildToZ());
            buf.writeVarInt(climate.size());
            climate.forEach((id, e) -> {
                buf.writeIdentifier(id);
                buf.writeFloat(e.offset());
                buf.writeFloat(e.swing());
                buf.writeFloat(e.seaAir());
                buf.writeBoolean(e.ashLand());
                buf.writeBoolean(e.neverFreezes());
                buf.writeBoolean(e.sea());
                buf.writeBoolean(e.desert());
                buf.writeBoolean(e.dustStorms());
                buf.writeFloat(e.snowLine());
                Lift l = e.snowLift();
                buf.writeBoolean(l != null);
                if (l != null) {
                    floats(buf, l.z());
                    floats(buf, l.blocks());
                    buf.writeFloat(l.northLine());
                    buf.writeFloat(l.northFromZ());
                    buf.writeFloat(l.northToZ());
                }
            });
            WindData.write(buf, wind);
        }

        private static Payload read(RegistryByteBuf buf) {
            double[] s = doubles(buf);
            Latitude lat = new Latitude(doubles(buf), doubles(buf), buf.readDouble(), buf.readDouble());
            int n = buf.readVarInt();
            Map<Identifier, Entry> m = new HashMap<>();
            for (int i = 0; i < n; i++) {
                Identifier id = buf.readIdentifier();
                float offset = buf.readFloat(), swing = buf.readFloat(), seaAir = buf.readFloat();
                boolean ash = buf.readBoolean(), freeze = buf.readBoolean(), sea = buf.readBoolean();
                boolean desert = buf.readBoolean(), dust = buf.readBoolean();
                float line = buf.readFloat();
                Lift lift = buf.readBoolean() ? new Lift(floats(buf), floats(buf), buf.readFloat(), buf.readFloat(), buf.readFloat()) : null;
                m.put(id, new Entry(offset, swing, seaAir, ash, freeze, sea, desert, dust, line, lift));
            }
            return new Payload(s, m, lat, WindData.read(buf));
        }

        private static void doubles(RegistryByteBuf buf, double[] v) {
            buf.writeVarInt(v.length);
            for (double d : v) buf.writeDouble(d);
        }

        private static double[] doubles(RegistryByteBuf buf) {
            double[] v = new double[buf.readVarInt()];
            for (int i = 0; i < v.length; i++) v[i] = buf.readDouble();
            return v;
        }

        private static void floats(RegistryByteBuf buf, float[] v) {
            buf.writeVarInt(v.length);
            for (float f : v) buf.writeFloat(f);
        }

        private static float[] floats(RegistryByteBuf buf) {
            float[] v = new float[buf.readVarInt()];
            for (int i = 0; i < v.length; i++) v[i] = buf.readFloat();
            return v;
        }

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }
}

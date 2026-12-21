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

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Cloud skies from datapacks: data/<namespace>/middle-earth/sky/*.json, applied in file id order.
 * Each file lists biomes (ids or #tags) and any of:
 * - sky fields: coverage, darkness (0-1), tint [r, g, b], base and thickness (blocks), mist, caps, ash, plume, haze,
 *   wisps, rain_bias, dust, sea, gloom, cold. A file with sky fields is a sky, and its biomes take it.
 * - own_sky: false, the biomes have no sky of their own and take the one around them (true makes an all-default sky)
 * - peak: true, the biomes count as peaks
 * - default: true, this sky stands over every biome no file names
 * - off_map: true, this sky stands beyond the edge of the map
 * A biome in several files takes its sky and its peak flag from the last file that sets them.
 * The server sends the resolved table to each player. The client's fallback, until then or on a server without the
 * mod, is assets/<namespace>/middle-earth/sky/*.json from resource packs, else the mod's own data files.
 */
public final class SkyData {
    public static final String FOLDER = "middle-earth/sky";
    public static final int NO_SKY = -1;
    // sky indices are stored as signed bytes per map pixel
    public static final int MAX_PROFILES = 127;

    public record Profile(float coverage, float darkness, float r, float g, float b, float base, float thickness,
                          float mist, float caps, float ash, float plume, float haze, float wisps, float rainBias,
                          float dust, float sea, float gloom, float cold) {
    }

    // only if no sky file can be read at all
    private static final Profile FALLBACK = new Profile(0.45f, 0.1f, 1, 1, 1, 320, 100, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);

    private static final String[] SKY_FIELDS = {"coverage", "darkness", "tint", "base", "thickness", "mist", "caps", "ash",
            "plume", "haze", "wisps", "rain_bias", "dust", "sea", "gloom", "cold"};

    /** the skies by index, each listed biome's sky index (NO_SKY for none of its own), and the peaks biomes */
    public record Table(List<Profile> profiles, int defaultIndex, int offMapIndex, Map<Identifier, Integer> sky,
                        Set<Identifier> peaks) {
        public int skyOf(Identifier biome) {
            return sky.getOrDefault(biome, defaultIndex);
        }
    }

    public record Rule(List<Identifier> ids, List<TagKey<Biome>> tags, Profile profile, boolean noSky, Boolean peak,
                       boolean isDefault, boolean offMap) {
    }

    private static volatile List<Rule> rules;
    private static volatile Table table;

    static {
        rules = readBundled();
        table = resolve(rules, null);
    }

    private SkyData() {
    }

    public static Table table() {
        return table;
    }

    /** server data reload; if every file fails, the mod's own files are used */
    public static void load(ResourceManager manager) {
        List<Rule> loaded = readPack(manager);
        if (loaded == null) loaded = readBundled();
        rules = List.copyOf(loaded);
        table = resolve(rules, null);
    }

    /** resolves #tag entries against the live biome registry */
    public static void bindTags(DynamicRegistryManager registries) {
        table = resolve(rules, registries);
    }

    public static void syncAll(MinecraftServer server) {
        if (server == null) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) send(p);
    }

    public static void send(ServerPlayerEntity player) {
        if (ServerPlayNetworking.canSend(player, Payload.ID)) ServerPlayNetworking.send(player, new Payload(table));
    }

    public static Table resolve(List<Rule> rs, DynamicRegistryManager registries) {
        List<Profile> profiles = new ArrayList<>();
        Map<Identifier, Integer> sky = new HashMap<>();
        Set<Identifier> peaks = new HashSet<>();
        int def = -1, off = -1;
        List<RegistryEntry.Reference<Biome>> biomes = registries == null ? List.of()
                : registries.getOptional(RegistryKeys.BIOME).map(r -> r.streamEntries().toList()).orElse(List.of());
        for (Rule r : rs) {
            int index = NO_SKY;
            if (r.profile() != null) {
                if (profiles.size() >= MAX_PROFILES) {
                    MiddleEarth.LOGGER.logWarn("More than " + MAX_PROFILES + " cloud skies; the rest are left out");
                    continue;
                }
                index = profiles.size();
                profiles.add(r.profile());
                if (r.isDefault()) def = index;
                if (r.offMap()) off = index;
            }
            List<Identifier> ids = new ArrayList<>(r.ids());
            if (!r.tags().isEmpty()) {
                for (RegistryEntry.Reference<Biome> b : biomes) {
                    if (r.tags().stream().anyMatch(b::isIn)) ids.add(b.registryKey().getValue());
                }
            }
            for (Identifier id : ids) {
                if (r.profile() != null || r.noSky()) sky.put(id, index);
                if (r.peak() != null) {
                    if (r.peak()) peaks.add(id);
                    else peaks.remove(id);
                }
            }
        }
        if (profiles.isEmpty()) profiles.add(FALLBACK);
        if (def < 0) def = 0;
        if (off < 0) off = def;
        return new Table(List.copyOf(profiles), def, off, Map.copyOf(sky), Set.copyOf(peaks));
    }

    private static Rule parse(JsonElement element) {
        JsonObject json = element.getAsJsonObject();
        List<Identifier> ids = new ArrayList<>();
        List<TagKey<Biome>> tags = new ArrayList<>();
        if (json.has("biomes")) {
            for (JsonElement b : json.getAsJsonArray("biomes")) {
                String s = b.getAsString();
                if (s.startsWith("#")) tags.add(TagKey.of(RegistryKeys.BIOME, Identifier.of(s.substring(1))));
                else ids.add(Identifier.of(s));
            }
        }
        Boolean ownSky = json.has("own_sky") ? json.get("own_sky").getAsBoolean() : null;
        boolean hasSky = false;
        for (String key : SKY_FIELDS) hasSky |= json.has(key);
        boolean isProfile = ownSky != null ? ownSky : hasSky;
        Boolean peak = json.has("peak") ? json.get("peak").getAsBoolean() : null;
        return new Rule(List.copyOf(ids), List.copyOf(tags), isProfile ? profile(json) : null, Boolean.FALSE.equals(ownSky),
                peak, flag(json, "default"), flag(json, "off_map"));
    }

    private static Profile profile(JsonObject o) {
        JsonArray tint = o.has("tint") ? o.getAsJsonArray("tint") : null;
        return new Profile(f(o, "coverage", 0.45f), f(o, "darkness", 0.1f),
                tint != null ? tint.get(0).getAsFloat() : 1, tint != null ? tint.get(1).getAsFloat() : 1, tint != null ? tint.get(2).getAsFloat() : 1,
                f(o, "base", 320), f(o, "thickness", 100), f(o, "mist", 0), f(o, "caps", 0), f(o, "ash", 0), f(o, "plume", 0),
                f(o, "haze", 0), f(o, "wisps", 0.3f), f(o, "rain_bias", 0),
                f(o, "dust", 0), f(o, "sea", 0), f(o, "gloom", 0), f(o, "cold", 0));
    }

    private static float f(JsonObject o, String key, float fallback) {
        return o.has(key) ? o.get(key).getAsFloat() : fallback;
    }

    private static boolean flag(JsonObject o, String key) {
        return o.has(key) && o.get(key).getAsBoolean();
    }

    /** the sky files in a resource manager's FOLDER; null when there are files but none could be read */
    public static List<Rule> readPack(ResourceManager manager) {
        List<Rule> out = new ArrayList<>();
        var files = new TreeMap<>(manager.findResources(FOLDER, id -> id.getPath().endsWith(".json")));
        for (Map.Entry<Identifier, Resource> file : files.entrySet()) {
            try (Reader reader = file.getValue().getReader()) {
                out.add(parse(JsonParser.parseReader(reader)));
            } catch (Exception e) {
                MiddleEarth.LOGGER.logWarn("Couldn't read " + file.getKey() + ": " + e);
            }
        }
        return out.isEmpty() && !files.isEmpty() ? null : out;
    }

    /** the mod's own sky files, read from the jar */
    public static List<Rule> readBundled() {
        List<Rule> out = new ArrayList<>();
        try {
            Path dir = FabricLoader.getInstance().getModContainer(MiddleEarth.MOD_ID)
                    .flatMap(c -> c.findPath("data/" + MiddleEarth.MOD_ID + "/" + FOLDER)).orElse(null);
            if (dir == null) return out;
            List<Path> files;
            try (Stream<Path> s = Files.list(dir)) {
                files = s.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList();
            }
            for (Path p : files) {
                try (Reader reader = Files.newBufferedReader(p)) {
                    out.add(parse(JsonParser.parseReader(reader)));
                } catch (Exception e) {
                    MiddleEarth.LOGGER.logWarn("Couldn't read " + p + ": " + e);
                }
            }
        } catch (Exception e) {
            MiddleEarth.LOGGER.logWarn("Couldn't read the built-in sky files: " + e);
        }
        return out;
    }

    /** the resolved sky table, sent on join and after a reload */
    public record Payload(Table table) implements CustomPayload {
        public static final Id<Payload> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "sky"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.of(Payload::write, Payload::read);

        private void write(RegistryByteBuf buf) {
            buf.writeVarInt(table.profiles().size());
            for (Profile p : table.profiles()) {
                for (float v : new float[]{p.coverage(), p.darkness(), p.r(), p.g(), p.b(), p.base(), p.thickness(), p.mist(),
                        p.caps(), p.ash(), p.plume(), p.haze(), p.wisps(), p.rainBias(), p.dust(), p.sea(), p.gloom(), p.cold()}) {
                    buf.writeFloat(v);
                }
            }
            buf.writeVarInt(table.defaultIndex());
            buf.writeVarInt(table.offMapIndex());
            buf.writeVarInt(table.sky().size());
            table.sky().forEach((id, index) -> {
                buf.writeIdentifier(id);
                buf.writeVarInt(index);
            });
            buf.writeVarInt(table.peaks().size());
            for (Identifier id : table.peaks()) buf.writeIdentifier(id);
        }

        private static Payload read(RegistryByteBuf buf) {
            int n = Math.min(buf.readVarInt(), MAX_PROFILES);
            List<Profile> profiles = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                float[] v = new float[18];
                for (int k = 0; k < v.length; k++) v[k] = buf.readFloat();
                profiles.add(new Profile(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11], v[12],
                        v[13], v[14], v[15], v[16], v[17]));
            }
            if (profiles.isEmpty()) profiles.add(FALLBACK);
            int def = buf.readVarInt(), off = buf.readVarInt();
            int count = buf.readVarInt();
            Map<Identifier, Integer> sky = new HashMap<>();
            for (int i = 0; i < count; i++) sky.put(buf.readIdentifier(), buf.readVarInt());
            int peakCount = buf.readVarInt();
            Set<Identifier> peaks = new HashSet<>();
            for (int i = 0; i < peakCount; i++) peaks.add(buf.readIdentifier());
            int size = profiles.size();
            return new Payload(new Table(List.copyOf(profiles), def < size ? def : 0, off < size ? off : 0, sky, peaks));
        }

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }
}

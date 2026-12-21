package net.sevenstars.middleearth.common.weather;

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
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Biome fog from datapacks: data/<namespace>/middle-earth/fog/*.json, applied in file id order.
 * Each file lists biomes (ids or #tags) and any of:
 * - start, end: the fog in rain or snow, as fractions of the view distance (end above 0 and at most 1, start from -1
 *   up to below the end; a negative start thickens the fog at the camera)
 * - clear_start, clear_end: the fog under a clear sky, the same as start and end when left out
 * - underground_start, underground_end: cave fog in blocks from the camera, whatever the view distance
 * - no_fog: true, the biomes lose any fog an earlier file gave them
 * A biome in several files takes each kind of fog from the last file that sets it.
 * The server sends the resolved table to each player; the client's fallback is the mod's own files.
 */
public final class BiomeFogData {
    public static final String FOLDER = "middle-earth/fog";

    public record Fog(float start, float end, float clearStart, float clearEnd) {
        public Fog {
            check("", start, end);
            check("clear ", clearStart, clearEnd);
        }

        private static void check(String kind, float start, float end) {
            if (!(end > 0 && end <= 1))
                throw new IllegalArgumentException("The %sfog end %s must be above 0 and at most 1".formatted(kind, end));
            if (!(start < end && start >= -1))
                throw new IllegalArgumentException("The %sfog start %s must be at least -1 and below the end %s".formatted(kind, start, end));
        }
    }

    public record Underground(float start, float end) {
        public Underground {
            if (!(start >= 0 && start < end))
                throw new IllegalArgumentException("The underground fog %s to %s must start at 0 or more and before it ends".formatted(start, end));
        }
    }

    public record Table(Map<Identifier, Fog> surface, Map<Identifier, Underground> underground) {
        public static final Table EMPTY = new Table(Map.of(), Map.of());
    }

    public record Rule(List<Identifier> ids, List<TagKey<Biome>> tags, Fog fog, Underground underground, boolean none) {
    }

    private static volatile List<Rule> rules;
    private static volatile Table table;

    static {
        rules = readBundled();
        table = resolve(rules, null);
    }

    private BiomeFogData() {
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
        Map<Identifier, Fog> surface = new HashMap<>();
        Map<Identifier, Underground> underground = new HashMap<>();
        List<RegistryEntry.Reference<Biome>> biomes = registries == null ? List.of()
                : registries.getOptional(RegistryKeys.BIOME).map(r -> r.streamEntries().toList()).orElse(List.of());
        for (Rule r : rs) {
            List<Identifier> ids = new ArrayList<>(r.ids());
            if (!r.tags().isEmpty()) {
                for (RegistryEntry.Reference<Biome> b : biomes) {
                    if (r.tags().stream().anyMatch(b::isIn)) ids.add(b.registryKey().getValue());
                }
            }
            for (Identifier id : ids) {
                if (r.none()) {
                    surface.remove(id);
                    underground.remove(id);
                }
                if (r.fog() != null) surface.put(id, r.fog());
                if (r.underground() != null) underground.put(id, r.underground());
            }
        }
        return new Table(Map.copyOf(surface), Map.copyOf(underground));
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
        Fog fog = null;
        if (json.has("start") || json.has("end")) {
            float start = req(json, "start"), end = req(json, "end");
            fog = new Fog(start, end, f(json, "clear_start", start), f(json, "clear_end", end));
        }
        Underground underground = null;
        if (json.has("underground_start") || json.has("underground_end"))
            underground = new Underground(req(json, "underground_start"), req(json, "underground_end"));
        boolean none = json.has("no_fog") && json.get("no_fog").getAsBoolean();
        return new Rule(List.copyOf(ids), List.copyOf(tags), fog, underground, none);
    }

    private static float req(JsonObject o, String key) {
        if (!o.has(key)) throw new IllegalArgumentException("missing \"" + key + "\"");
        return o.get(key).getAsFloat();
    }

    private static float f(JsonObject o, String key, float fallback) {
        return o.has(key) ? o.get(key).getAsFloat() : fallback;
    }

    /** the fog files in a resource manager's FOLDER; null when there are files but none could be read */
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

    /** the mod's own fog files, read from the jar */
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
            MiddleEarth.LOGGER.logWarn("Couldn't read the built-in fog files: " + e);
        }
        return out;
    }

    /** the resolved fog table, sent on join and after a reload */
    public record Payload(Table table) implements CustomPayload {
        public static final Id<Payload> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "fog"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.of(Payload::write, Payload::read);

        private void write(RegistryByteBuf buf) {
            buf.writeVarInt(table.surface().size());
            table.surface().forEach((id, fog) -> {
                buf.writeIdentifier(id);
                buf.writeFloat(fog.start());
                buf.writeFloat(fog.end());
                buf.writeFloat(fog.clearStart());
                buf.writeFloat(fog.clearEnd());
            });
            buf.writeVarInt(table.underground().size());
            table.underground().forEach((id, fog) -> {
                buf.writeIdentifier(id);
                buf.writeFloat(fog.start());
                buf.writeFloat(fog.end());
            });
        }

        // a value the records refuse drops only that biome's fog
        private static Payload read(RegistryByteBuf buf) {
            Map<Identifier, Fog> surface = new HashMap<>();
            int n = buf.readVarInt();
            for (int i = 0; i < n; i++) {
                Identifier id = buf.readIdentifier();
                float s = buf.readFloat(), e = buf.readFloat(), cs = buf.readFloat(), ce = buf.readFloat();
                try {
                    surface.put(id, new Fog(s, e, cs, ce));
                } catch (IllegalArgumentException ignored) {
                }
            }
            Map<Identifier, Underground> underground = new HashMap<>();
            n = buf.readVarInt();
            for (int i = 0; i < n; i++) {
                Identifier id = buf.readIdentifier();
                float s = buf.readFloat(), e = buf.readFloat();
                try {
                    underground.put(id, new Underground(s, e));
                } catch (IllegalArgumentException ignored) {
                }
            }
            return new Payload(new Table(Map.copyOf(surface), Map.copyOf(underground)));
        }

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }
}

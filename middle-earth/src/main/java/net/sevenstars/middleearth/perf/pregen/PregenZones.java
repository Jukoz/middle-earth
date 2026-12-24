package net.sevenstars.middleearth.perf.pregen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.registry.Registry;
import net.minecraft.resource.Resource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapUtils;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import org.joml.Vector2d;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * The areas pre-generation covers, as circles of chunks:
 *  - tier 1: every faction spawn point in the faction data, at the radius the zones file gives (96 chunks);
 *  - tiers 2 and 3: the places listed in data/middle-earth/pregen/zones.json, in map pixels like the faction data.
 * Every datapack's copy of the file is read, so a datapack adds places (or changes the faction radius) without code.
 */
public final class PregenZones {
    public static final Identifier FILE = MiddleEarth.id("pregen/zones.json");
    private static final int DEFAULT_FACTION_RADIUS = 96;

    /** One circle: its centre chunk and radius in chunks. */
    public record Zone(String name, int tier, int chunkX, int chunkZ, int radius) {
        boolean contains(int x, int z) {
            long dx = x - chunkX, dz = z - chunkZ;
            return dx * dx + dz * dz <= (long) radius * radius;
        }
    }

    private PregenZones() {
    }

    /** Every zone up to maxTier, tier 1 first, in a fixed order (the walk and its saved progress depend on it). */
    public static List<Zone> load(MinecraftServer server, int maxTier) {
        int factionRadius = DEFAULT_FACTION_RADIUS;
        List<Zone> listed = new ArrayList<>();
        for (Resource resource : server.getResourceManager().getAllResources(FILE)) {
            try (Reader reader = resource.getReader()) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                if (root.has("faction_spawn_radius")) factionRadius = root.get("faction_spawn_radius").getAsInt();
                JsonArray zones = root.has("zones") ? root.getAsJsonArray("zones") : new JsonArray();
                for (JsonElement e : zones) {
                    JsonObject z = e.getAsJsonObject();
                    listed.add(zone(z.get("name").getAsString(), z.get("tier").getAsInt(),
                            z.get("x").getAsDouble(), z.get("z").getAsDouble(), z.get("radius").getAsInt()));
                }
            } catch (Exception e) {
                MiddleEarth.LOGGER.logError("Pre-generation zones in " + resource.getPackId() + " can't be read: " + e);
            }
        }

        List<Zone> out = new ArrayList<>();
        Registry<Faction> factions = server.getRegistryManager().getOrThrow(DynamicRegistriesME.FACTION);
        List<Map.Entry<net.minecraft.registry.RegistryKey<Faction>, Faction>> entries = new ArrayList<>(factions.getEntrySet());
        entries.sort(Comparator.comparing(e -> e.getKey().getValue().toString()));
        for (Map.Entry<net.minecraft.registry.RegistryKey<Faction>, Faction> entry : entries) {
            Faction faction = entry.getValue();
            if (faction.getSpawnData() == null) continue;
            for (SpawnData spawn : faction.getSpawnData().getSpawnList()) {
                if (!spawn.isDynamic()) continue;
                out.add(zone(spawn.getIdentifier().toString(), 1, spawn.getCoordinates().x, spawn.getCoordinates().z, factionRadius));
            }
        }
        out.addAll(listed);
        out.removeIf(z -> z.tier > maxTier || z.radius < 0);
        out.sort(Comparator.comparingInt(Zone::tier));
        return out;
    }

    // map pixels to the chunk at their world position
    private static Zone zone(String name, int tier, double pixelX, double pixelZ, int radius) {
        Vector2d world = MiddleEarthMapUtils.getInstance().getWorldCoordinateFromInitialMap(pixelX, pixelZ);
        return new Zone(name, tier, Math.floorDiv((int) world.x, 16), Math.floorDiv((int) world.y, 16), radius);
    }

    /** A short fingerprint of a zone list, so saved progress is only resumed on the list it was made for. */
    public static String fingerprint(List<Zone> zones) {
        long h = 1125899906842597L;
        for (Zone z : zones) h = 31 * h + (z.name.hashCode() * 31L + z.chunkX) * 31L * 31L + z.chunkZ * 31L + z.radius + z.tier;
        return Long.toHexString(h);
    }
}

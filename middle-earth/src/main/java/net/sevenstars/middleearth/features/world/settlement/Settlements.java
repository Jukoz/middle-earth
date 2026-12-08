package net.sevenstars.middleearth.features.world.settlement;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.world.save.RegionRecordStore;
import net.sevenstars.middleearth.features.world.save.WorldSaves;
import net.sevenstars.middleearth.features.world.save.WorldState;
import net.sevenstars.middleearth.features.world.registry.WorldRegistries;
import net.sevenstars.middleearth.resources.datas.structure_features.StructureFeatureData;
import net.sevenstars.middleearth.block.special.structureManager.marker.MarkerKind;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Settlement and outpost records, one store per dimension. A record is made when a structure named by a
 * settlement type is placed, and its id comes from the structure's start, so placing it again changes nothing.
 * Claims grow with stage; where two would overlap, the nearer centre wins, which splits them halfway.
 */
public final class Settlements {
    public static final int[] CLAIM_RADII = {64, 96, 128, 192, 256};
    private static final int AREA_SIZE = 512;

    private static final Map<RegistryKey<World>, RegionRecordStore<SettlementRecord>> STORES = new HashMap<>();
    private static final Set<UUID> QUEUED = ConcurrentHashMap.newKeySet();
    private static final Deque<Runnable> WAITING_FOR_AREA = new ArrayDeque<>();
    private static Map<Identifier, Identifier> typeByStructure = Map.of();
    private static boolean indexed = false;

    private Settlements() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(Settlements::indexTypes);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            STORES.clear();
            QUEUED.clear();
            WAITING_FOR_AREA.clear();
            typeByStructure = Map.of();
            indexed = false;
        });
    }

    // Called from world generation threads for every chunk a structure is placed in
    public static void onStructurePlaced(StructureWorldAccess world, StructureStart start) {
        Identifier structure = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getId(start.getStructure());
        if (structure == null)
            return;
        ServerWorld serverWorld = world.toServerWorld();
        RegistryKey<World> dimension = serverWorld.getRegistryKey();
        UUID id = idOf(dimension, structure, start.getPos());
        if (!QUEUED.add(id))
            return;
        BlockPos center = start.getBoundingBox().getCenter();
        MinecraftServer server = serverWorld.getServer();
        server.execute(() -> create(server, dimension, structure, id, center));
    }

    /** Takes in save areas loaded in the background and retries records that were waiting on them. Once a tick. */
    public static void tick(MinecraftServer server) {
        STORES.values().forEach(RegionRecordStore::poll);
        for (int i = WAITING_FOR_AREA.size(); i > 0; i--)
            WAITING_FOR_AREA.pollFirst().run();
    }

    /** True once the 9 save areas around a point are in memory; otherwise starts loading the missing ones. */
    public static boolean areasReady(ServerWorld world, int x, int z) {
        RegionRecordStore<SettlementRecord> store = store(world.getServer(), world.getRegistryKey());
        boolean ready = true;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                ready &= store.ready(x + dx * AREA_SIZE, z + dz * AREA_SIZE);
        return ready;
    }

    public static boolean readyFor(ServerWorld world, UUID id) {
        return store(world.getServer(), world.getRegistryKey()).readyFor(id);
    }

    public static @Nullable SettlementRecord get(ServerWorld world, UUID id) {
        return store(world.getServer(), world.getRegistryKey()).get(id);
    }

    public static Set<UUID> ids(ServerWorld world) {
        return store(world.getServer(), world.getRegistryKey()).ids();
    }

    public static @Nullable SettlementRecord forStart(ServerWorld world, StructureStart start) {
        Identifier structure = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getId(start.getStructure());
        return structure == null ? null : get(world, idOf(world.getRegistryKey(), structure, start.getPos()));
    }

    public static @Nullable SettlementType typeOf(MinecraftServer server, SettlementRecord record) {
        return server.getRegistryManager().getOrThrow(WorldRegistries.SETTLEMENT_TYPE).get(record.type());
    }

    /** Records in the 512-block areas around a point, enough to cover the largest claim. */
    public static List<SettlementRecord> nearby(ServerWorld world, int x, int z) {
        RegionRecordStore<SettlementRecord> store = store(world.getServer(), world.getRegistryKey());
        List<SettlementRecord> found = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                found.addAll(store.inArea(x + dx * AREA_SIZE, z + dz * AREA_SIZE));
        return found;
    }

    public static @Nullable SettlementRecord claimAt(ServerWorld world, int x, int z) {
        SettlementRecord best = null;
        double bestDistance = Double.MAX_VALUE;
        for (SettlementRecord record : nearby(world, x, z)) {
            if (record.kind() != SettlementType.Kind.SETTLEMENT)
                continue;
            double distance = horizontalDistance(record.center(), x, z);
            if (distance <= stageRadius(record) && distance < bestDistance) {
                best = record;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** The claim's reach from its centre: the stage radius, cut to half the distance to the nearest other settlement. */
    public static double claimRadius(ServerWorld world, SettlementRecord record) {
        if (record.kind() != SettlementType.Kind.SETTLEMENT)
            return 0;
        double radius = stageRadius(record);
        for (SettlementRecord other : nearby(world, record.center().getX(), record.center().getZ()))
            if (other != record && !other.id().equals(record.id()) && other.kind() == SettlementType.Kind.SETTLEMENT)
                radius = Math.min(radius, horizontalDistance(other.center(), record.center().getX(), record.center().getZ()) / 2);
        return radius;
    }

    public static int stageRadius(SettlementRecord record) {
        return CLAIM_RADII[Math.clamp(record.stage(), 0, CLAIM_RADII.length - 1)];
    }

    /** Takes the NPC site's survey: bed count and store chests every time, and residents (beds and NPC spawn markers) once. */
    public static void surveyed(ServerWorld world, StructureStart start, List<StructureFeatureData.Bed> beds,
                                List<StructureFeatureData.Marker> markers, List<BlockPos> storeChests) {
        SettlementRecord record = forStart(world, start);
        if (record == null)
            return;
        if (record.beds() != beds.size() || !record.storeChests().equals(storeChests)) {
            record.setLayout(beds.size(), storeChests);
            store(world.getServer(), world.getRegistryKey()).markChanged(record.id());
        }
        if (record.residentsCounted())
            return;
        Map<String, Integer> counted = new HashMap<>();
        for (StructureFeatureData.Bed bed : beds)
            bed.tag().ifPresent(tag -> counted.merge(tag.job().map(Identifier::getPath).orElse("villager"), 1, Integer::sum));
        for (StructureFeatureData.Marker marker : markers)
            if (marker.kind() == MarkerKind.SPAWN_NPC)
                counted.merge(marker.value().substring(marker.value().indexOf(':') + 1), marker.count(), Integer::sum);
        if (counted.isEmpty())
            return;
        record.setResidents(counted);
        store(world.getServer(), world.getRegistryKey()).markChanged(record.id());
    }

    public static void markChanged(ServerWorld world, SettlementRecord record) {
        store(world.getServer(), world.getRegistryKey()).markChanged(record.id());
    }

    public static void put(ServerWorld world, SettlementRecord record) {
        store(world.getServer(), world.getRegistryKey()).put(record);
    }

    static UUID idOf(RegistryKey<World> dimension, Identifier structure, ChunkPos start) {
        return UUID.nameUUIDFromBytes((dimension.getValue() + "|" + structure + "|" + start.toLong()).getBytes(StandardCharsets.UTF_8));
    }

    private static void create(MinecraftServer server, RegistryKey<World> dimension, Identifier structure, UUID id, BlockPos center) {
        if (!indexed)
            indexTypes(server);
        Identifier typeId = typeByStructure.get(structure);
        if (typeId == null)
            return;
        RegionRecordStore<SettlementRecord> store = store(server, dimension);
        if (!store.ready(center.getX(), center.getZ())) {
            WAITING_FOR_AREA.addLast(() -> create(server, dimension, structure, id, center));
            return;
        }
        if (store.get(id) != null)
            return;
        SettlementType type = server.getRegistryManager().getOrThrow(WorldRegistries.SETTLEMENT_TYPE).get(typeId);
        if (type == null)
            return;
        String name = type.kind() == SettlementType.Kind.SETTLEMENT ? pickName(server, typeId, type, id) : "";
        SettlementRecord record = new SettlementRecord(id, typeId, structure, name, type.faction(), type.kind(), 0, center, type.defaultResidents(), false);
        SettlementDays.economyOf(record, SettlementRules.get(server));
        store.put(record);
        ServerWorld world = server.getWorld(dimension);
        if (world != null)
            SettlementTicks.track(world, record);
    }

    private static String pickName(MinecraftServer server, Identifier typeId, SettlementType type, UUID id) {
        WorldState state = WorldState.get(server);
        String name = chooseName(type, typeId, state.usedSettlementNames(), id);
        state.useSettlementName(typeId, name);
        return name;
    }

    /** Whether any settlement in the world, generated or player-named, already has this name, ignoring case. */
    public static boolean nameTaken(MinecraftServer server, String name) {
        return WorldState.get(server).usedSettlementNames().contains(name.toLowerCase(Locale.ROOT));
    }

    /** Takes a player-chosen name so generation never hands it out; false if it was already taken. */
    public static boolean reserveName(MinecraftServer server, Identifier owner, String name) {
        if (nameTaken(server, name))
            return false;
        WorldState.get(server).useSettlementName(owner, name);
        return true;
    }

    // An unused hand-made name, then an unused start + end, then a hand-made name with a numeral; each picked by the id.
    // Names count as used across every type and player name in the world, ignoring case.
    public static String chooseName(SettlementType type, Identifier typeId, Collection<String> usedNames, UUID id) {
        Set<String> used = new HashSet<>();
        usedNames.forEach(n -> used.add(n.toLowerCase(Locale.ROOT)));
        List<String> free = type.names().stream().filter(n -> !used.contains(n.toLowerCase(Locale.ROOT))).toList();
        if (!free.isEmpty())
            return free.get(Math.floorMod(id.hashCode(), free.size()));
        List<String> joined = new ArrayList<>();
        for (String start : type.nameParts().starts())
            for (String end : type.nameParts().ends())
                if (!start.equalsIgnoreCase(end)) {
                    String name = start + end;
                    if (!used.contains(name.toLowerCase(Locale.ROOT)) && !type.names().contains(name))
                        joined.add(name);
                }
        if (!joined.isEmpty())
            return joined.get(Math.floorMod(id.hashCode(), joined.size()));
        String base = type.names().isEmpty() ? typeId.getPath() : type.names().get(Math.floorMod(id.hashCode(), type.names().size()));
        int round = 2;
        while (used.contains((base + " " + numeral(round)).toLowerCase(Locale.ROOT)))
            round++;
        return base + " " + numeral(round);
    }

    private static String numeral(int n) {
        String[] tens = {"", "X", "XX", "XXX", "XL", "L", "LX", "LXX", "LXXX", "XC"};
        String[] ones = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX"};
        return n < 100 ? tens[n / 10] + ones[n % 10] : String.valueOf(n);
    }

    private static void indexTypes(MinecraftServer server) {
        Registry<SettlementType> types = server.getRegistryManager().getOrThrow(WorldRegistries.SETTLEMENT_TYPE);
        Map<Identifier, Identifier> index = new HashMap<>();
        for (var entry : types.getEntrySet())
            for (Identifier structure : entry.getValue().structures())
                index.putIfAbsent(structure, entry.getKey().getValue());
        typeByStructure = Map.copyOf(index);
        indexed = true;
    }

    private static RegionRecordStore<SettlementRecord> store(MinecraftServer server, RegistryKey<World> dimension) {
        return STORES.computeIfAbsent(dimension, d -> WorldSaves.open(server,
                "settlements/" + d.getValue().getNamespace() + "_" + d.getValue().getPath(),
                SettlementRecord.CODEC, SettlementRecord::id, r -> new int[]{r.center().getX(), r.center().getZ()}));
    }

    private static double horizontalDistance(BlockPos center, int x, int z) {
        double dx = center.getX() - x, dz = center.getZ() - z;
        return Math.sqrt(dx * dx + dz * dz);
    }
}

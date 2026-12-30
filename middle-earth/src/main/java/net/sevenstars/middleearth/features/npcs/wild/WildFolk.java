package net.sevenstars.middleearth.features.npcs.wild;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;
import net.minecraft.world.rule.GameRules;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventDataLookup;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.features.npcs.NpcEntityTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Bands of wild folk, spawned by their own attempt because vanilla's natural spawning would fill a mob cap with them.
// Keeps no state: a player's turn comes from the world time and the player's id
public class WildFolk {
    // Wild NPCs allowed within RANGE of a player, a band's whole size counted
    private static final int LIMIT = 8;
    // Past this, a wild NPC despawns at once
    private static final int RANGE = 128;
    // Ticks between a player's attempts
    private static final int INTERVAL = 400;
    private static final int MIN_DISTANCE = 24;
    private static final int MAX_DISTANCE = 48;
    // No resident this close to the spot
    private static final int RESIDENT_MARGIN = 64;
    // Members stand this far from the leader
    private static final int SCATTER = 5;

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(WildFolk::tick);
    }

    private static void tick(ServerWorld world) {
        // The time a turn comes from stands still in a frozen world
        if(!world.getTickManager().shouldTick() || !DimensionRegistryME.isInMiddleEarth(world) || world.getDifficulty() == Difficulty.PEACEFUL || !world.getGameRules().getValue(GameRules.DO_MOB_SPAWNING))
            return;
        for(ServerPlayerEntity player : world.getPlayers())
            if(!player.isSpectator() && Math.floorMod(world.getTime() + player.getUuid().hashCode(), INTERVAL) == 0)
                attempt(world, player);
    }

    private static void attempt(ServerWorld world, ServerPlayerEntity player) {
        // The entities of a chunk load after its blocks, and those not there yet would not be counted
        if(!ChunkPos.stream(new ChunkPos(player.getBlockPos()), RANGE >> 4).allMatch(chunk -> !world.isChunkLoaded(chunk.x, chunk.z) || world.isChunkLoaded(chunk.toLong())))
            return;
        Random random = world.random;
        int count = world.getEntitiesByClass(NpcEntity.class, around(world, player.getBlockPos(), RANGE), NpcEntity::isWild).size();
        if(count >= LIMIT)
            return;
        double angle = random.nextDouble() * Math.PI * 2;
        double distance = random.nextBetween(MIN_DISTANCE, MAX_DISTANCE);
        int x = player.getBlockX() + (int) Math.round(Math.cos(angle) * distance);
        int z = player.getBlockZ() + (int) Math.round(Math.sin(angle) * distance);
        // The members' ground has to be there too, and the height of a column that is not loaded would load it
        if(!world.isRegionLoaded(x - SCATTER - 1, z - SCATTER - 1, x + SCATTER + 1, z + SCATTER + 1))
            return;
        BlockPos spot = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        if(!standable(world, spot) || world.isPlayerInRange(x + 0.5, spot.getY(), z + 0.5, MIN_DISTANCE))
            return;
        Optional<WildSpawnEventData> pick = BiomeEventDataLookup.pickWildFolk(world, world.getBiome(spot), spot, random);
        if(pick.isEmpty() || !world.getEntitiesByClass(NpcEntity.class, around(world, spot, RESIDENT_MARGIN), NpcEntity::isResident).isEmpty())
            return;

        // The band is spawned whole or not at all
        Registry<NpcClass> classes = world.getRegistryManager().getOrThrow(DynamicRegistriesME.NPC_CLASS);
        WildSpawnEventData row = pick.get();
        RegistryEntry<NpcClass> leaderClass = classes.getOrThrow(row.getNpcClass());
        if(!mountFits(world, leaderClass, spot))
            return;
        List<RegistryEntry<NpcClass>> members = new ArrayList<>();
        for(WildSpawnEventData.PartyMember member : row.getParty()) {
            RegistryEntry<NpcClass> memberClass = classes.getOrThrow(member.npcClass());
            for(int i = random.nextBetween(member.min(), member.max()); i > 0; i--)
                members.add(memberClass);
        }
        int size = seats(leaderClass);
        for(RegistryEntry<NpcClass> member : members)
            size += seats(member);
        if(count + size > LIMIT)
            return;

        NpcEntity leader = NpcEntity.spawnWild(world, leaderClass, spot, null);
        for(RegistryEntry<NpcClass> member : members) {
            BlockPos at = spot.add(random.nextBetween(-SCATTER, SCATTER), 0, random.nextBetween(-SCATTER, SCATTER));
            at = new BlockPos(at.getX(), world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()), at.getZ());
            NpcEntity.spawnWild(world, member, standable(world, at) ? at : spot, leader);
        }
        row.broadcastMessage(world, spot);
    }

    // The NPC and the riders its mount carries
    private static int seats(RegistryEntry<NpcClass> npcClass) {
        return 1 + npcClass.value().mount().map(mount -> mount.passengers().size()).orElse(0);
    }

    // Wider than its rider
    private static boolean mountFits(ServerWorld world, RegistryEntry<NpcClass> npcClass, BlockPos pos) {
        return npcClass.value().mount().map(mount -> world.isSpaceEmpty(mount.type().getSpawnBox(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))).orElse(true);
    }

    // Solid ground to stand on and room for an NPC, which is the same for every race
    private static boolean standable(ServerWorld world, BlockPos pos) {
        return SpawnLocationTypes.ON_GROUND.isSpawnPositionOk(world, pos, NpcEntityTypes.HUMAN) && !world.getBlockState(pos.down()).isIn(BlockTags.LOGS);
    }

    private static Box around(ServerWorld world, BlockPos center, int reach) {
        return new Box(center.getX() - reach, world.getBottomY(), center.getZ() - reach, center.getX() + reach, world.getTopYInclusive(), center.getZ() + reach);
    }
}

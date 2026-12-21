package net.sevenstars.middleearth.features.generation;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.biome.SpawnSettings;
import net.minecraft.world.rule.GameRules;
import net.sevenstars.middleearth.features.generation.biomes.caves.DepthBands;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.utils.SpawnUtil;

// The deeps below y -64 spawn on their own: vanilla's spawner neither picks spots down there nor counts what lives
// there (DeepSpawnMixin), so surface and upper-cave spawning keep their full caps. This pass only runs around players
// who are down there, with its own cap per player.
public final class DeepSpawner {
    public static final int TOP = DepthBands.SHALLOW_FLOOR;
    private static final int INTERVAL = 20;      // ticks between passes
    private static final int NEAR = 24;          // a player this far above TOP already counts as down there
    private static final int CAP = 10;           // deep monsters around one player
    private static final int RADIUS = 40, MIN_DISTANCE = 16, VERTICAL = 24;
    private static final int TRIES = 6;

    private DeepSpawner() {
    }

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(DeepSpawner::tick);
    }

    public static boolean isDeep(Entity entity) {
        return entity.getY() < TOP && entity.getEntityWorld().getRegistryKey() == DimensionRegistryME.ME_WORLD_KEY;
    }

    private static void tick(ServerWorld world) {
        if (world.getRegistryKey() != DimensionRegistryME.ME_WORLD_KEY || world.getTime() % INTERVAL != 0) return;
        if (!world.shouldSpawnMonsters() || !world.getGameRules().getValue(GameRules.DO_MOB_SPAWNING)) return;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (!player.isSpectator() && player.getY() < TOP + NEAR) {
                spawnAround(world, player);
            }
        }
    }

    private static void spawnAround(ServerWorld world, ServerPlayerEntity player) {
        int bottom = world.getBottomY();
        Box area = new Box(player.getX() - RADIUS, bottom, player.getZ() - RADIUS, player.getX() + RADIUS, TOP, player.getZ() + RADIUS);
        if (world.getEntitiesByClass(MobEntity.class, area, mob -> !mob.isPersistent() && mob.getType().getSpawnGroup() == SpawnGroup.MONSTER).size() >= CAP) return;
        Random random = world.getRandom();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int i = 0; i < TRIES; i++) {
            double angle = random.nextDouble() * Math.PI * 2, distance = MIN_DISTANCE + random.nextDouble() * (RADIUS - MIN_DISTANCE);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance), z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            int y = Math.min(TOP - 1, (int) player.getY() + random.nextBetween(-VERTICAL, VERTICAL));
            // down to the first floor
            pos.set(x, y, z);
            int stop = Math.max(bottom + 1, y - VERTICAL);
            while (pos.getY() > stop && !(world.isAir(pos) && world.getBlockState(pos.down()).isSolidBlock(world, pos.down()))) pos.move(0, -1, 0);
            if (pos.getY() <= stop) continue;
            var entries = world.getBiome(pos).value().getSpawnSettings().getSpawnEntries(SpawnGroup.MONSTER);
            if (entries.isEmpty()) continue;
            SpawnSettings.SpawnEntry entry = entries.getOrEmpty(random).orElse(null);
            if (entry == null) continue;
            EntityType<?> type = entry.type();
            BlockPos at = pos.toImmutable();
            if (!SpawnRestriction.isSpawnPosAllowed(type, world, at) || !SpawnRestriction.canSpawn(type, world, SpawnReason.NATURAL, at, random)) continue;
            if (!SpawnUtil.canCreatureSpawn(type, world, SpawnReason.NATURAL, at, random)) continue;
            if (!(type.create(world, SpawnReason.NATURAL) instanceof MobEntity mob)) continue;
            mob.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360, 0);
            if (!mob.canSpawn(world, SpawnReason.NATURAL) || !mob.canSpawn(world)) {
                mob.discard();
                continue;
            }
            mob.initialize(world, world.getLocalDifficulty(at), SpawnReason.NATURAL, null);
            world.spawnEntityAndPassengers(mob);
            return;
        }
    }
}

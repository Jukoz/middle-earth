package net.sevenstars.middleearth.features.deepcreatures;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LightType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.rule.GameRules;
import net.sevenstars.middleearth.config.GameplayConfigME;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.caves.Labyrinths;
import net.sevenstars.middleearth.features.generation.caves.Lake;
import net.sevenstars.middleearth.features.generation.caves.MistyCaves;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Spawns the deep creatures apart from DeepSpawner: once a second around each player below y -32 under the Misty
 * Mountains, up to the configured caps, in block light 0 (fish excepted). The Lung Kraken is placed once per deep
 * lake of the wet region. The fungus dead gather at the abandoned deep camps and match the camp's people.
 */
public final class DeepCreatureSpawner {
    private static final int INTERVAL = 20, TOP = -32, DEEP = -64, SILENT_BELOW = -120;
    private static final int MIN_DISTANCE = 16, VERTICAL = 24, TRIES = 4;
    private static final int PROBE_Y = -100; // the deep region under a column
    private static final int KRAKEN_WATER_MIN = -200, KRAKEN_WATER_MAX = -118;
    private static final int CAMP_REACH = 32;
    private static final float CAMP_FUNGUS = 0.6f;
    private static final Set<EntityType<?>> COUNTED = Set.of(DeepCreatures.FREAR, DeepCreatures.FREAR_BABY, DeepCreatures.ISOPOD,
        DeepCreatures.SILENT_ONE, DeepCreatures.FUNGUS_DWARF, DeepCreatures.FUNGUS_ORC, DeepCreatures.FUNGUS_GOBLIN, DeepCreatures.FUNGUS_TROLL);

    private enum Kind {ISOPOD, FUNGUS, BABIES, SILENT, FREAR}
    private static final int[] WEIGHTS = {40, 25, 10, 10, 4};
    private static final int WEIGHT_TOTAL = java.util.Arrays.stream(WEIGHTS).sum();
    private static final int SILENT_CEILING_MIN = 10, SILENT_CEILING_MAX = 40;

    private DeepCreatureSpawner() {
    }

    static void register() {
        ServerTickEvents.END_WORLD_TICK.register(DeepCreatureSpawner::tick);
    }

    private static void tick(ServerWorld world) {
        if (!GameplayConfigME.DEEP_CREATURES || world.getRegistryKey() != DimensionRegistryME.ME_WORLD_KEY || world.getTime() % INTERVAL != 7) return;
        if (!world.getGameRules().getValue(GameRules.DO_MOB_SPAWNING)) return;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator() || player.getY() >= TOP) continue;
            fish(world, player);
            if (!world.shouldSpawnMonsters()) continue;
            creatures(world, player);
            kraken(world, player);
        }
    }

    private static void creatures(ServerWorld world, ServerPlayerEntity player) {
        if (world.getEntitiesByClass(MobEntity.class, countArea(player), m -> COUNTED.contains(m.getType()) && !m.isPersistent()).size()
            >= GameplayConfigME.DEEP_CREATURE_CAP) return;
        Random random = world.getRandom();
        Kind kind = pick(random);
        for (int i = 0; i < TRIES; i++) {
            BlockPos floor = floorNear(world, player, random);
            if (floor == null || world.getLightLevel(LightType.BLOCK, floor) > 0) continue;
            RegistryKey<Biome> theme = theme(world, floor);
            if (theme == null) continue;
            int[] camp = Labyrinths.campNear(world.getSeed(), MiddleEarthMapRuntime.getInstance(), floor.getX(), floor.getY(), floor.getZ(), CAMP_REACH);
            Kind here = camp != null && random.nextFloat() < CAMP_FUNGUS ? Kind.FUNGUS : kind;
            if (spawn(world, player, here, floor, theme, camp, random)) return;
        }
    }

    private static Kind pick(Random random) {
        int roll = random.nextInt(WEIGHT_TOTAL);
        for (int i = 0; i < WEIGHTS.length; i++) {
            if ((roll -= WEIGHTS[i]) < 0) return Kind.values()[i];
        }
        return Kind.ISOPOD;
    }

    private static boolean spawn(ServerWorld world, ServerPlayerEntity player, Kind kind, BlockPos floor, RegistryKey<Biome> theme, @Nullable int[] camp, Random random) {
        boolean deep = floor.getY() < DEEP;
        int open = openAbove(world, floor, SILENT_CEILING_MAX);
        switch (kind) {
            case ISOPOD -> {
                if (!deep || hot(world, floor)) return false;
                IsopodEntity isopod = place(world, DeepCreatures.ISOPOD, floor, random);
                if (isopod != null && random.nextBoolean() && open <= 10 && open >= 3) {
                    isopod.refreshPositionAndAngles(floor.getX() + 0.5, floor.getY() + open - 0.75, floor.getZ() + 0.5, random.nextFloat() * 360, 0);
                    isopod.setClinging(true);
                }
                return isopod != null;
            }
            case FUNGUS -> {
                // camps in the orc mazes sit above the deep line
                if (camp == null && (!deep || random.nextBoolean() || theme == BiomeKeyRegistryME.NAMELESS_DEEPS && random.nextBoolean())) return false;
                int count = camp != null ? 3 + random.nextInt(3) : 2 + random.nextInt(2);
                boolean any = false;
                for (int n = 0; n < count; n++) {
                    EntityType<FungusDeadEntity> type = camp != null ? campKind(random, open, camp[3] == 1) : fungusKind(random, open);
                    BlockPos at = n == 0 ? floor : floorAround(world, floor, random);
                    if (at != null) any |= place(world, type, at, random) != null;
                }
                return any;
            }
            case BABIES -> {
                if (!deep || theme == BiomeKeyRegistryME.GNAWED_TUNNELS || open < 12) return false;
                int count = 3 + random.nextInt(4);
                for (int n = 0; n < count; n++) {
                    place(world, DeepCreatures.FREAR_BABY, floor.up(5 + random.nextInt(4)).add(random.nextInt(5) - 2, 0, random.nextInt(5) - 2), random);
                }
                return true;
            }
            case SILENT -> {
                if (floor.getY() >= SILENT_BELOW || open < SILENT_CEILING_MIN || open >= SILENT_CEILING_MAX) return false;
                SilentOneEntity silent = place(world, DeepCreatures.SILENT_ONE, floor.up(open - 1), random);
                if (silent == null) return false;
                silent.refreshPositionAndAngles(floor.getX() + 0.5, floor.getY() + open - silent.getHeight(), floor.getZ() + 0.5, random.nextFloat() * 360, 0);
                silent.hang();
                return true;
            }
            case FREAR -> {
                if (!world.getEntitiesByClass(FrearEntity.class, player.getBoundingBox().expand(96), f -> true).isEmpty()) return false;
                if (open < 4) return false;
                return place(world, DeepCreatures.FREAR, floor, random) != null;
            }
        }
        return false;
    }

    private static EntityType<FungusDeadEntity> fungusKind(Random random, int open) {
        int roll = random.nextInt(100);
        if (roll < 10 && open >= 4) return DeepCreatures.FUNGUS_TROLL;
        if (roll < 30) return DeepCreatures.FUNGUS_ORC;
        if (roll < 65) return DeepCreatures.FUNGUS_GOBLIN;
        return DeepCreatures.FUNGUS_DWARF;
    }

    private static EntityType<FungusDeadEntity> campKind(Random random, int open, boolean dwarf) {
        int roll = random.nextInt(100);
        if (roll < 10 && open >= 4) return DeepCreatures.FUNGUS_TROLL;
        if (dwarf) return DeepCreatures.FUNGUS_DWARF;
        return roll < 50 ? DeepCreatures.FUNGUS_ORC : DeepCreatures.FUNGUS_GOBLIN;
    }

    private static void fish(ServerWorld world, ServerPlayerEntity player) {
        if (world.getEntitiesByClass(BlindCaveFishEntity.class, countArea(player), f -> !f.isPersistent()).size() >= GameplayConfigME.DEEP_FISH_CAP) return;
        Random random = world.getRandom();
        BlockPos water = waterNear(world, player, random);
        if (water == null || water.getY() >= DEEP || theme(world, water) == null) return;
        int count = 3 + random.nextInt(4);
        for (int n = 0; n < count; n++) {
            BlockPos at = water.add(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
            if (world.getFluidState(at).isIn(FluidTags.WATER)) place(world, DeepCreatures.BLIND_CAVE_FISH, at, random);
        }
    }

    // every lower-tier lake of the wet region holds a kraken: placed in its deepest water at the centre the first time
    // that chunk is loaded around a player. A slain one comes back only after the configured wait, if ever
    private static void kraken(ServerWorld world, ServerPlayerEntity player) {
        if (world.getTime() % (INTERVAL * 5) != 7) return;
        MistyCaves caves = caves(world.getSeed());
        BlockPos at = player.getBlockPos();
        for (Lake lake : caves.lakesNear(MiddleEarthMapRuntime.getInstance(), at.getX() & ~15, at.getZ() & ~15)) {
            if (!lake.deepTier() || lake.topWater() < KRAKEN_WATER_MIN || lake.topWater() > KRAKEN_WATER_MAX) continue;
            int x = lake.centreX(), z = lake.centreZ();
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            BlockPos bottom = new BlockPos(x, lake.bottomWater() + 1, z);
            if (theme(world, bottom) != BiomeKeyRegistryME.NAMELESS_DEEPS) continue;
            if (!world.getFluidState(bottom).isIn(FluidTags.WATER) || !world.getFluidState(bottom.up(4)).isIn(FluidTags.WATER)) continue;
            if (!KrakenLakes.due(world, x, z, GameplayConfigME.KRAKEN_RESPAWN_DAYS * 24000L)) continue;
            if (!world.getEntitiesByClass(LungKrakenEntity.class, new Box(bottom).expand(GameplayConfigME.KRAKEN_SPACING), k -> true).isEmpty()) continue;
            if (place(world, DeepCreatures.LUNG_KRAKEN, bottom, world.getRandom()) != null) KrakenLakes.mark(world, x, z);
        }
    }

    private static volatile MistyCaves cavesForSeed;

    private static MistyCaves caves(long seed) {
        MistyCaves c = cavesForSeed;
        if (c == null || c.seed() != seed) cavesForSeed = c = new MistyCaves(seed);
        return c;
    }

    private static int radius() {
        return Math.max(MIN_DISTANCE + 1, GameplayConfigME.DEEP_SPAWN_RADIUS);
    }

    private static Box countArea(ServerPlayerEntity player) {
        return player.getBoundingBox().expand(radius() + 16, VERTICAL + 16, radius() + 16);
    }

    @Nullable
    private static <T extends MobEntity> T place(ServerWorld world, EntityType<T> type, BlockPos at, Random random) {
        T mob = type.create(world, SpawnReason.NATURAL);
        if (mob == null) return null;
        mob.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360, 0);
        if (!world.isSpaceEmpty(mob)) {
            mob.discard();
            return null;
        }
        mob.initialize(world, world.getLocalDifficulty(at), SpawnReason.NATURAL, null);
        world.spawnEntity(mob);
        return mob;
    }

    // the deep region under this column, or null away from the Misty Mountains
    @Nullable
    private static RegistryKey<Biome> theme(ServerWorld world, BlockPos pos) {
        var biome = world.getBiome(new BlockPos(pos.getX(), Math.min(pos.getY(), PROBE_Y), pos.getZ()));
        if (biome.matchesKey(BiomeKeyRegistryME.NAMELESS_DEEPS)) return BiomeKeyRegistryME.NAMELESS_DEEPS;
        if (biome.matchesKey(BiomeKeyRegistryME.GNAWED_TUNNELS)) return BiomeKeyRegistryME.GNAWED_TUNNELS;
        if (biome.matchesKey(BiomeKeyRegistryME.GLOWWORM_GROTTO)) return BiomeKeyRegistryME.GLOWWORM_GROTTO;
        return null;
    }

    @Nullable
    private static BlockPos floorNear(ServerWorld world, ServerPlayerEntity player, Random random) {
        double angle = random.nextDouble() * Math.PI * 2, distance = MIN_DISTANCE + random.nextDouble() * (radius() - MIN_DISTANCE);
        int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance), z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
        int y = Math.min(TOP - 1, (int) player.getY() + random.nextBetween(-VERTICAL, VERTICAL));
        return floorBelow(world, new BlockPos(x, y, z), VERTICAL);
    }

    @Nullable
    private static BlockPos floorAround(ServerWorld world, BlockPos near, Random random) {
        return floorBelow(world, near.add(random.nextInt(7) - 3, 2, random.nextInt(7) - 3), 6);
    }

    @Nullable
    private static BlockPos floorBelow(ServerWorld world, BlockPos start, int reach) {
        BlockPos.Mutable pos = start.mutableCopy();
        int stop = Math.max(world.getBottomY() + 1, start.getY() - reach);
        while (pos.getY() > stop) {
            if (world.isAir(pos) && world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) return pos.toImmutable();
            pos.move(0, -1, 0);
        }
        return null;
    }

    @Nullable
    private static BlockPos waterNear(ServerWorld world, ServerPlayerEntity player, Random random) {
        double angle = random.nextDouble() * Math.PI * 2, distance = 8 + random.nextDouble() * (radius() - 8);
        int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance), z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
        BlockPos.Mutable pos = new BlockPos.Mutable(x, Math.min(TOP - 1, (int) player.getY() + VERTICAL), z);
        for (int i = 0; i < VERTICAL * 2; i++, pos.move(0, -1, 0)) {
            FluidState fluid = world.getFluidState(pos);
            if (fluid.isIn(FluidTags.WATER) && fluid.isStill()) return pos.toImmutable();
        }
        return null;
    }

    private static int openAbove(ServerWorld world, BlockPos floor, int max) {
        BlockPos.Mutable pos = floor.mutableCopy();
        int open = 0;
        while (open < max && world.isAir(pos)) {
            open++;
            pos.move(0, 1, 0);
        }
        return open;
    }

    // magma or lava close by: the hot zone near the deep floor
    private static boolean hot(ServerWorld world, BlockPos floor) {
        for (BlockPos pos : BlockPos.iterate(floor.add(-3, -2, -3), floor.add(3, 1, 3))) {
            BlockState state = world.getBlockState(pos);
            if (state.isOf(Blocks.MAGMA_BLOCK) || state.getFluidState().isIn(FluidTags.LAVA)) return true;
        }
        return false;
    }
}

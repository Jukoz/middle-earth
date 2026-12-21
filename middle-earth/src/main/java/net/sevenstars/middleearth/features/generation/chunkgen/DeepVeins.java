package net.sevenstars.middleearth.features.generation.chunkgen;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.chunk.Chunk;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.block.registration.OreStoneSetRegistryME;
import net.sevenstars.middleearth.block.special.gems.GemKind;
import net.sevenstars.middleearth.block.special.gems.GemOreBlock;
import net.sevenstars.middleearth.block.special.gems.GemOreStone;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.caves.DepthBands;
import net.sevenstars.middleearth.features.generation.caves.BlockBuffer;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;

// Ore veins in the medgon of the deeps. Each vein belongs to a cell and is worked out whole from the cell's seed, then
// only its blocks inside the chunk are written, so a vein crossing chunk borders lines up. Veins only replace medgon.
//  iron    the commonest, thick banded ribbons
//  galena  lead with silver and some zinc through it
//  gold    thin, quartz-veined, low down near the hot zone
//  mithril short dense veins below -120, rarer, twice as common under Moria's three mountains
// Gems sit beside their host: ruby by galena (silver), beryl by gold, opal by iron.
final class DeepVeins {
    private static final int CELL = 48;
    private static final int REACH = 34; // furthest a vein's block lies from its cell's centre line, half length plus radius
    private static final int MITHRIL_CELL = 64;
    private static final int MITHRIL_TOP = -120;
    private static final int MITHRIL_REACH = 24;
    private static final int TOP = -48;

    private static final int[][] MORIA_PEAKS = {{48464, 35970}, {48376, 36657}, {49197, 36254}};
    private static final int PEAK_REACH = 2500;

    private enum Kind { IRON, GALENA, GOLD }

    private DeepVeins() {
    }

    static void dress(Chunk chunk, BlockBuffer blocks, DepthBands.ChunkFloors floors, long seed) {
        if (floors == null) return;
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        MiddleEarthMapRuntime map = MiddleEarthMapRuntime.getInstance();
        Block medgon = StoneBlockSetRegistryME.MEDGON_SET.baseBlocks.base();
        for (int cx = Math.floorDiv(startX - REACH, CELL); cx <= Math.floorDiv(startX + 15 + REACH, CELL); cx++) {
            for (int cz = Math.floorDiv(startZ - REACH, CELL); cz <= Math.floorDiv(startZ + 15 + REACH, CELL); cz++) {
                Random random = Random.create(hash(seed, cx, cz, 0x51ED27L));
                int veins = 1 + random.nextInt(3);
                for (int v = 0; v < veins; v++) vein(blocks, map, medgon, random, cx, cz, startX, startZ, seed);
            }
        }
        for (int cx = Math.floorDiv(startX - MITHRIL_REACH, MITHRIL_CELL); cx <= Math.floorDiv(startX + 15 + MITHRIL_REACH, MITHRIL_CELL); cx++) {
            for (int cz = Math.floorDiv(startZ - MITHRIL_REACH, MITHRIL_CELL); cz <= Math.floorDiv(startZ + 15 + MITHRIL_REACH, MITHRIL_CELL); cz++) {
                Random random = Random.create(hash(seed, cx, cz, 0x3A7F11L));
                int x = cx * MITHRIL_CELL + random.nextInt(MITHRIL_CELL);
                int z = cz * MITHRIL_CELL + random.nextInt(MITHRIL_CELL);
                int count = underPeaks(x, z) ? 2 : 1;
                for (int v = 0; v < count; v++) {
                    if (v > 0) {
                        x = cx * MITHRIL_CELL + random.nextInt(MITHRIL_CELL);
                        z = cz * MITHRIL_CELL + random.nextInt(MITHRIL_CELL);
                    }
                    mithril(blocks, map, medgon, random, x, z, startX, startZ, seed);
                }
            }
        }
    }

    private static void vein(BlockBuffer blocks, MiddleEarthMapRuntime map, Block medgon, Random random, int cx, int cz, int startX, int startZ, long seed) {
        int x0 = cx * CELL + random.nextInt(CELL);
        int z0 = cz * CELL + random.nextInt(CELL);
        float roll = random.nextFloat();
        Kind kind = roll < 0.5f ? Kind.IRON : roll < 0.82f ? Kind.GALENA : Kind.GOLD;
        int length = 20 + random.nextInt(41);
        double yaw = random.nextDouble() * Math.PI * 2;
        double pitch = (random.nextDouble() - 0.5) * 0.7;
        double radius = switch (kind) {
            case IRON -> 1.6 + random.nextDouble();
            case GALENA -> 1.2 + random.nextDouble() * 0.8;
            case GOLD -> 1.0 + random.nextDouble() * 0.6;
        };
        double wave = 14 + random.nextDouble() * 20;
        double swing = 2 + random.nextDouble() * 4;
        float gemChance = kind == Kind.GOLD ? 0.5f : kind == Kind.GALENA ? 0.35f : 0.25f;
        int gems = random.nextFloat() < gemChance ? 1 + random.nextInt(3) : 0;
        long blockSeed = random.nextLong();
        int floor = DepthBands.deepFloor(map, x0, z0, seed);
        if (floor >= DepthBands.SHALLOW_FLOOR) return;
        int low = floor + 4;
        int high = kind == Kind.GOLD ? Math.min(TOP, floor + HotZone.DEEP_HOT + 20) : TOP;
        if (high <= low) return;
        int y0 = low + random.nextInt(high - low);
        if (x0 + REACH < startX || x0 - REACH > startX + 15 || z0 + REACH < startZ || z0 - REACH > startZ + 15) return;

        double dx = Math.cos(yaw) * Math.cos(pitch), dy = Math.sin(pitch), dz = Math.sin(yaw) * Math.cos(pitch);
        double px = -Math.sin(yaw), pz = Math.cos(yaw);
        BlockState iron = OreStoneSetRegistryME.MEDGON.iron_ore().getDefaultState();
        BlockState lead = OreStoneSetRegistryME.MEDGON.lead_ore().getDefaultState();
        BlockState silver = OreStoneSetRegistryME.MEDGON.silver_ore().getDefaultState();
        BlockState zinc = OreStoneSetRegistryME.MEDGON.zinc_ore().getDefaultState();
        BlockState gold = OreStoneSetRegistryME.MEDGON.gold_ore().getDefaultState();
        BlockState quartzite = StoneBlockSetRegistryME.QUARTZITE_SET.baseBlocks.base().getDefaultState();
        for (int t = 0; t <= length; t++) {
            double along = t - length / 2.0;
            double side = swing * Math.sin(t / wave * Math.PI * 2);
            double x = x0 + dx * along + px * side;
            double y = y0 + dy * along;
            double z = z0 + dz * along + pz * side;
            double r = radius * Math.sqrt(Math.sin(Math.PI * (t + 0.5) / (length + 1)));
            int ri = (int) Math.ceil(r);
            if (x + ri < startX || x - ri > startX + 15 || z + ri < startZ || z - ri > startZ + 15) continue;
            for (int bx = (int) Math.floor(x - r); bx <= x + r; bx++) {
                if (bx < startX || bx > startX + 15) continue;
                for (int bz = (int) Math.floor(z - r); bz <= z + r; bz++) {
                    if (bz < startZ || bz > startZ + 15) continue;
                    for (int by = (int) Math.floor(y - r); by <= y + r; by++) {
                        double ex = bx + 0.5 - x, ey = by + 0.5 - y, ez = bz + 0.5 - z;
                        if (ex * ex + ey * ey + ez * ez > r * r) continue;
                        int h = (int) (hash(blockSeed, bx, bz, by) >>> 33);
                        if (h % 10 >= 7) continue;
                        if (!blocks.get(bx, by, bz).isOf(medgon)) continue;
                        BlockState ore = switch (kind) {
                            case IRON -> iron;
                            case GALENA -> h % 13 < 4 ? silver : h % 13 < 6 ? zinc : lead;
                            case GOLD -> h % 11 < 3 ? quartzite : gold;
                        };
                        blocks.put(bx, by, bz, ore);
                    }
                }
            }
        }
        GemKind gem = kind == Kind.IRON ? GemKind.OPAL : kind == Kind.GALENA ? GemKind.RUBY : GemKind.BERYL;
        Random gemRandom = Random.create(blockSeed ^ 0x6E6D);
        for (int g = 0; g < gems; g++) {
            int t = 2 + gemRandom.nextInt(Math.max(1, length - 3));
            double along = t - length / 2.0;
            double side = swing * Math.sin(t / wave * Math.PI * 2) + (gemRandom.nextBoolean() ? 1 : -1) * (radius + 1);
            int bx = (int) Math.floor(x0 + dx * along + px * side);
            int by = (int) Math.floor(y0 + dy * along) + gemRandom.nextInt(3) - 1;
            int bz = (int) Math.floor(z0 + dz * along + pz * side);
            if (bx < startX || bx > startX + 15 || bz < startZ || bz > startZ + 15) continue;
            if (!blocks.get(bx, by, bz).isOf(medgon)) continue;
            blocks.put(bx, by, bz, NatureBlockRegistryME.GEM_ORE.getDefaultState().with(GemOreBlock.GEM, gem).with(GemOreBlock.STONE, GemOreStone.MEDGON));
        }
    }

    // 15-40 ore along a short wandering path
    private static void mithril(BlockBuffer blocks, MiddleEarthMapRuntime map, Block medgon, Random random, int x0, int z0, int startX, int startZ, long seed) {
        int count = 15 + random.nextInt(26);
        int floor = DepthBands.deepFloor(map, x0, z0, seed);
        int low = floor + 3;
        if (MITHRIL_TOP <= low) return;
        int y = low + random.nextInt(MITHRIL_TOP - low);
        int x = x0, z = z0;
        BlockState ore = OreStoneSetRegistryME.MEDGON.mithril_ore().getDefaultState();
        int dir = random.nextInt(4);
        for (int i = 0; i < count; i++) {
            if (x >= startX && x <= startX + 15 && z >= startZ && z <= startZ + 15 && blocks.get(x, y, z).isOf(medgon)) {
                blocks.put(x, y, z, ore);
            }
            int step = random.nextInt(6);
            if (step < 3) dir = random.nextInt(4);
            if (step == 5) y += random.nextBoolean() ? 1 : -1;
            else {
                x += dir == 0 ? 1 : dir == 1 ? -1 : 0;
                z += dir == 2 ? 1 : dir == 3 ? -1 : 0;
            }
        }
    }

    private static boolean underPeaks(int x, int z) {
        for (int[] peak : MORIA_PEAKS) {
            if ((long) (x - peak[0]) * (x - peak[0]) + (long) (z - peak[1]) * (z - peak[1]) < (long) PEAK_REACH * PEAK_REACH) return true;
        }
        return false;
    }

    private static long hash(long seed, long a, long b, long c) {
        long h = seed ^ a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ h >>> 29;
    }
}

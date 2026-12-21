package net.sevenstars.middleearth.features.generation.chunkgen;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.chunk.Chunk;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.block.special.gems.GemKind;
import net.sevenstars.middleearth.block.special.gems.GemOreBlock;
import net.sevenstars.middleearth.block.special.gems.GemOreStone;
import net.sevenstars.middleearth.features.generation.biomes.caves.DepthBands;
import net.sevenstars.middleearth.features.generation.biomes.caves.DeepThemes;
import net.sevenstars.middleearth.features.generation.caves.BlockBuffer;
import net.sevenstars.middleearth.features.generation.caves.MistyCaves;
import net.sevenstars.middleearth.features.generation.noise.SimplexNoise;

// the hot bottom of the world: the lowest DEEP_HOT blocks over a deep floor, and the band over the old lava sea elsewhere.
// Its rock carries magma blobs, basalt and blackstone; its caves get lava cracks in the floor, lava spouts from walls
// and ceilings, and adamant beside the magma
final class HotZone {
    static final int DEEP_HOT = 20; // about the bottom tenth of the deep dark
    private static final int DEEP_FADE = 8;
    private static final int SHALLOW_TOP = -40;
    private static final int SHALLOW_FADE = 12;

    private static final float MAGMA_FROM = 0.62f;
    private static final float BASALT_FROM = 0.45f;
    private static final float BLACKSTONE_FROM = 0.55f;
    private static final float HEAT_EASE = 0.25f; // thresholds drop by this much at full heat
    private static final float TUFF_RIM = 0.08f; // tuff around the magma, this far below its threshold in noise

    private static final int CRACK_TRIES = 2;
    private static final float CRACK_CHANCE = 0.5f;
    private static final float SPOUT_CHANCE = 0.4f; // about one per two to three hot chunks
    private static final int ADAMANT_ONE_IN = 3;
    private static final int ADAMANT_TRIES = 60;
    private static final int POOL_DROP = 48; // furthest a spout's lava is followed down to its pool

    private static final BlockState MAGMA = Blocks.MAGMA_BLOCK.getDefaultState();
    private static final BlockState BASALT = Blocks.BASALT.getDefaultState();
    private static final BlockState BLACKSTONE = Blocks.BLACKSTONE.getDefaultState();
    private static final BlockState TUFF = Blocks.TUFF.getDefaultState();
    private static final BlockState LAVA = Blocks.LAVA.getDefaultState();
    private static final BlockState OBSIDIAN = Blocks.OBSIDIAN.getDefaultState();
    private static final BlockState AIR = Blocks.AIR.getDefaultState();

    private HotZone() {
    }

    // 0 to 1, full at the floor and fading out towards the top of the zone; the glow-worm grotto stays cool
    static float heat(int y, int floor, boolean cool) {
        if (cool) return 0;
        if (floor < DepthBands.SHALLOW_FLOOR) {
            return 1 - MistyCaves.smoothstep(floor + DEEP_HOT - DEEP_FADE, floor + DEEP_HOT, y);
        }
        return 1 - MistyCaves.smoothstep(SHALLOW_TOP - SHALLOW_FADE, SHALLOW_TOP, y);
    }

    static boolean cool(int x, int z, int floor, long seed) {
        return floor < DepthBands.SHALLOW_FLOOR && DeepThemes.at(x, z, seed) == DeepThemes.Theme.GROTTO;
    }

    static int top(int floor) {
        return floor < DepthBands.SHALLOW_FLOOR ? floor + DEEP_HOT : SHALLOW_TOP;
    }

    static BlockState rock(int x, int y, int z, float heat, BlockState base, long seed) {
        if (heat <= 0) return base;
        float ease = HEAT_EASE * heat;
        int ox = (int) (seed % 7001);
        int oz = (int) (seed % 6997);
        double magma = SimplexNoise.noise((x + ox) / 9.0, y / 7.0, (z + oz) / 9.0);
        if (magma > MAGMA_FROM - ease) return MAGMA;
        if (magma > MAGMA_FROM - ease - TUFF_RIM) return TUFF;
        if (SimplexNoise.noise((x - oz) / 17.0, y / 11.0, (z + ox) / 17.0) > BASALT_FROM + (1 - heat) * 0.5f - ease) return BASALT;
        if (SimplexNoise.noise((x + oz + 500) / 13.0, y / 9.0, (z - ox) / 13.0) > BLACKSTONE_FROM + (1 - heat) * 0.5f - ease) return BLACKSTONE;
        return base;
    }

    // cracks, spouts and adamant, all inside the chunk and seeded by it, so every chunk agrees with itself on a rerun
    static void dress(Chunk chunk, BlockBuffer blocks, DepthBands.ChunkFloors floors, long seed) {
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        Random random = Random.create(seed ^ chunk.getPos().toLong() * 0x2545F4914F6CDD1DL);
        int centreFloor = floors == null ? DepthBands.SHALLOW_FLOOR : floors.floor(8, 8);
        if (heat(centreFloor, centreFloor, cool(startX + 8, startZ + 8, centreFloor, seed)) <= 0) return;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int i = 0; i < CRACK_TRIES; i++) {
            if (random.nextFloat() < CRACK_CHANCE) crack(blocks, floors, startX, startZ, random, seed);
        }
        if (random.nextFloat() < SPOUT_CHANCE) spout(chunk, blocks, floors, startX, startZ, random, pos, seed);
        if (random.nextInt(ADAMANT_ONE_IN) == 0) adamant(blocks, floors, startX, startZ, random, seed);
    }

    private static int floorAt(DepthBands.ChunkFloors floors, int lx, int lz) {
        return floors == null ? DepthBands.SHALLOW_FLOOR : floors.floor(lx, lz);
    }

    private static boolean solid(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && state.isOpaque();
    }

    // a fissure across a cave floor, lava one to three blocks under the lip
    private static void crack(BlockBuffer blocks, DepthBands.ChunkFloors floors, int startX, int startZ, Random random, long seed) {
        int lx = 2 + random.nextInt(12);
        int lz = 2 + random.nextInt(12);
        int floor = floorAt(floors, lx, lz);
        int x = startX + lx;
        int z = startZ + lz;
        int y = groundBelow(blocks, x, top(floor) - 10, floor + 8, z);
        if (y == Integer.MIN_VALUE) return;
        double angle = random.nextDouble() * Math.PI * 2;
        double dx = Math.cos(angle);
        double dz = Math.sin(angle);
        int length = 4 + random.nextInt(17);
        int width = 1 + random.nextInt(2);
        int depth = 1 + random.nextInt(3);
        for (int t = 0; t < length; t++) {
            for (int w = 0; w < width; w++) {
                int cx = startX + (int) Math.round(lx + dx * t - dz * w);
                int cz = startZ + (int) Math.round(lz + dz * t + dx * w);
                if (cx - startX < 1 || cx - startX > 14 || cz - startZ < 1 || cz - startZ > 14) return;
                int ground = groundBelow(blocks, cx, y + 2, y - 2, cz);
                if (ground == Integer.MIN_VALUE) return;
                if (heat(ground, floorAt(floors, cx - startX, cz - startZ), cool(cx, cz, floorAt(floors, cx - startX, cz - startZ), seed)) <= 0.3f) return;
                for (int d = 0; d < depth; d++) {
                    seal(blocks, cx, ground - d, cz);
                    blocks.put(cx, ground - d, cz, AIR);
                }
                seal(blocks, cx, ground - depth, cz);
                if (!solid(blocks.get(cx, ground - depth - 1, cz))) blocks.put(cx, ground - depth - 1, cz, BASALT);
                blocks.put(cx, ground - depth, cz, nearWater(blocks, cx, ground - depth, cz) ? OBSIDIAN : LAVA);
            }
        }
    }

    // rock where a crack's side would open onto another cave, so its lava stays in
    private static void seal(BlockBuffer blocks, int x, int y, int z) {
        for (int i = 0; i < 4; i++) {
            int nx = x + (i == 0 ? 1 : i == 1 ? -1 : 0);
            int nz = z + (i == 2 ? 1 : i == 3 ? -1 : 0);
            if ((nx >> 4) != (x >> 4) || (nz >> 4) != (z >> 4)) continue;
            BlockState side = blocks.get(nx, y, nz);
            if (side.isAir() || !side.getFluidState().isEmpty() && !side.isOf(Blocks.LAVA)) blocks.put(nx, y, nz, BASALT);
        }
    }

    // a spring of lava breaking out of a ceiling, with a pool where it lands
    private static void spout(Chunk chunk, BlockBuffer blocks, DepthBands.ChunkFloors floors, int startX, int startZ, Random random, BlockPos.Mutable pos, long seed) {
        int lx = 2 + random.nextInt(12);
        int lz = 2 + random.nextInt(12);
        int floor = floorAt(floors, lx, lz);
        int x = startX + lx;
        int z = startZ + lz;
        for (int y = floor + 6; y < top(floor); y++) {
            if (!blocks.get(x, y, z).isAir() || !solid(blocks.get(x, y + 1, z)) || !solid(blocks.get(x, y + 2, z))) continue;
            if (heat(y, floor, cool(x, z, floor, seed)) <= 0.3f) return;
            int source = y + 1;
            for (int i = 0; i < 4; i++) {
                int nx = x + (i == 0 ? 1 : i == 1 ? -1 : 0);
                int nz = z + (i == 2 ? 1 : i == 3 ? -1 : 0);
                if (!solid(blocks.get(nx, source, nz))) return;
            }
            int pool = groundBelow(blocks, x, y, Math.max(floor, y - POOL_DROP), z);
            if (pool == Integer.MIN_VALUE || nearWater(blocks, x, pool, z)) return;
            blocks.put(x, source, z, LAVA);
            chunk.markBlockForPostProcessing(pos.set(x, source, z));
            for (int px = -1; px <= 1; px++) {
                for (int pz = -1; pz <= 1; pz++) {
                    if (Math.abs(px) + Math.abs(pz) == 2 && random.nextBoolean()) continue;
                    int cx = x + px;
                    int cz = z + pz;
                    if (cx - startX < 1 || cx - startX > 14 || cz - startZ < 1 || cz - startZ > 14) continue;
                    if (!solid(blocks.get(cx, pool, cz)) || !blocks.get(cx, pool + 1, cz).isAir()) continue;
                    seal(blocks, cx, pool, cz);
                    blocks.put(cx, pool, cz, nearWater(blocks, cx, pool, cz) ? OBSIDIAN : LAVA);
                }
            }
            return;
        }
    }

    // adamant grows only in rock beside magma: medgon, or the tuff rim around it
    private static void adamant(BlockBuffer blocks, DepthBands.ChunkFloors floors, int startX, int startZ, Random random, long seed) {
        int wanted = 1 + random.nextInt(2);
        Block medgon = GemOreStone.MEDGON.block();
        for (int i = 0; i < ADAMANT_TRIES && wanted > 0; i++) {
            int lx = 1 + random.nextInt(14);
            int lz = 1 + random.nextInt(14);
            int floor = floorAt(floors, lx, lz);
            int x = startX + lx;
            int z = startZ + lz;
            int y = floor + 1 + random.nextInt(Math.max(1, top(floor) - floor - 1));
            if (!blocks.get(x, y, z).isOf(Blocks.MAGMA_BLOCK)) continue;
            for (int d = 0; d < 6; d++) {
                int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0);
                int ny = y + (d == 2 ? 1 : d == 3 ? -1 : 0);
                int nz = z + (d == 4 ? 1 : d == 5 ? -1 : 0);
                if (nx - startX < 0 || nx - startX > 15 || nz - startZ < 0 || nz - startZ > 15) continue;
                BlockState host = blocks.get(nx, ny, nz);
                GemOreStone stone = host.isOf(medgon) ? GemOreStone.MEDGON : host.isOf(Blocks.TUFF) ? GemOreStone.TUFF : null;
                if (stone == null) continue;
                blocks.put(nx, ny, nz, NatureBlockRegistryME.GEM_ORE.getDefaultState()
                        .with(GemOreBlock.GEM, GemKind.ADAMANT).with(GemOreBlock.STONE, stone));
                wanted--;
                break;
            }
        }
    }

    // highest solid block from `from` down to `to` with two blocks of air over it, or MIN_VALUE
    private static int groundBelow(BlockBuffer blocks, int x, int from, int to, int z) {
        for (int y = from; y >= to; y--) {
            if (solid(blocks.get(x, y, z)) && blocks.get(x, y + 1, z).isAir() && blocks.get(x, y + 2, z).isAir()) return y;
        }
        return Integer.MIN_VALUE;
    }

    private static boolean nearWater(BlockBuffer blocks, int x, int y, int z) {
        for (int d = 0; d < 6; d++) {
            int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0);
            int ny = y + (d == 2 ? 1 : d == 3 ? -1 : 0);
            int nz = z + (d == 4 ? 1 : d == 5 ? -1 : 0);
            if ((nx >> 4) != (x >> 4) || (nz >> 4) != (z >> 4)) continue;
            if (blocks.get(nx, ny, nz).getFluidState().isIn(net.minecraft.registry.tag.FluidTags.WATER)) return true;
        }
        return false;
    }
}

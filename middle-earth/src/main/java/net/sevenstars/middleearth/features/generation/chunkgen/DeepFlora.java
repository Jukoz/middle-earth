package net.sevenstars.middleearth.features.generation.chunkgen;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CaveVines;
import net.minecraft.block.CaveVinesHeadBlock;
import net.minecraft.block.FlowerbedBlock;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.chunk.Chunk;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.caves.DeepThemes;
import net.sevenstars.middleearth.features.generation.biomes.caves.DepthBands;
import net.sevenstars.middleearth.features.generation.caves.BlockBuffer;

// Glowing life in the deep dark, never where the hot zone reaches: glowing moss on lake and grotto shores, the
// glowing mushrooms on cave floors, and vines with glowing fruit hanging from ceilings. Thickest in the glow-worm
// grotto, then the wet deeps with their lakes, sparse in the gnawed tunnels.
final class DeepFlora {
    private static final int TOP = -64;
    private static final float[] MUSHROOMS = {0.05f, 0.025f, 0.012f}; // grotto, wet, gnawed
    private static final float[] VINES = {0.008f, 0, 0}; // grotto only; at most one per column, under ceilings 4+ high
    private static final float SHORE_MOSS = 0.7f;
    private static final int VINE_MAX = 5;
    private static final float TILLERS = 0.4f; // share of mushrooms grown as clustered tillers
    private static final Direction[] FACINGS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private DeepFlora() {
    }

    static void dress(Chunk chunk, BlockBuffer blocks, DepthBands.ChunkFloors floors, long seed) {
        if (floors == null) return;
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        Random random = Random.create(seed ^ chunk.getPos().toLong() * 0x7F4A7C159E3779B9L);
        BlockState moss = NatureBlockRegistryME.GLOWMOSS_CARPET.getDefaultState();
        BlockState[] mushrooms = {NatureBlockRegistryME.GHOSTSHROOM.getDefaultState(), NatureBlockRegistryME.DEEP_FIRECAP.getDefaultState(),
                NatureBlockRegistryME.SKY_FIRECAP.getDefaultState()};
        BlockState[] tillers = {NatureBlockRegistryME.GHOSTSHROOM_TILLER.getDefaultState(), NatureBlockRegistryME.DEEP_FIRECAP_TILLER.getDefaultState(),
                NatureBlockRegistryME.SKY_FIRECAP_TILLER.getDefaultState()};
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int floor = floors.floor(lx, lz);
                if (floor >= DepthBands.SHALLOW_FLOOR) continue;
                int x = startX + lx, z = startZ + lz;
                DeepThemes.Theme theme = DeepThemes.at(x, z, seed);
                boolean cool = theme == DeepThemes.Theme.GROTTO;
                int kind = cool ? 0 : theme == DeepThemes.Theme.WET ? 1 : 2;
                int from = cool ? floor + 1 : HotZone.top(floor);
                boolean vined = false;
                for (int y = from; y < TOP; y++) {
                    BlockState here = blocks.get(x, y, z);
                    if (!here.isAir()) continue;
                    BlockState below = blocks.get(x, y - 1, z);
                    if (solid(below) && HotZone.heat(y, floor, cool) <= 0) {
                        if (shore(blocks, x, y, z)) {
                            if (random.nextFloat() < SHORE_MOSS) blocks.put(x, y, z, moss);
                        } else if (random.nextFloat() < MUSHROOMS[kind]) {
                            int pick = random.nextInt(mushrooms.length);
                            blocks.put(x, y, z, random.nextFloat() < TILLERS ? tillers[pick]
                                    .with(FlowerbedBlock.FLOWER_AMOUNT, 1 + random.nextInt(4)).with(FlowerbedBlock.HORIZONTAL_FACING, FACINGS[random.nextInt(4)]) : mushrooms[pick]);
                        }
                        continue;
                    }
                    if (!vined && solid(blocks.get(x, y + 1, z)) && blocks.get(x, y - 3, z).isAir() && random.nextFloat() < VINES[kind] && HotZone.heat(y, floor, cool) <= 0) {
                        vine(blocks, x, y, z, random);
                        vined = true;
                    }
                }
            }
        }
    }

    private static boolean solid(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && state.isOpaque();
    }

    // water beside the block over this ground, or beside the ground itself
    private static boolean shore(BlockBuffer blocks, int x, int y, int z) {
        for (int d = 0; d < 4; d++) {
            int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0);
            int nz = z + (d == 2 ? 1 : d == 3 ? -1 : 0);
            // the buffer holds this chunk only: past its edge there is nothing to read yet
            if ((nx >> 4) != (x >> 4) || (nz >> 4) != (z >> 4)) continue;
            if (blocks.get(nx, y, nz).getFluidState().isIn(FluidTags.WATER) || blocks.get(nx, y - 1, nz).getFluidState().isIn(FluidTags.WATER)) return true;
        }
        return false;
    }

    // hanging down from the ceiling at y, stopping short of the floor
    private static void vine(BlockBuffer blocks, int x, int y, int z, Random random) {
        int length = 1 + random.nextInt(VINE_MAX);
        int bottom = y;
        while (bottom > y - length + 1 && blocks.get(x, bottom - 1, z).isAir() && blocks.get(x, bottom - 2, z).isAir()) bottom--;
        for (int k = y; k > bottom; k--) {
            blocks.put(x, k, z, Blocks.CAVE_VINES_PLANT.getDefaultState().with(CaveVines.BERRIES, random.nextInt(3) == 0));
        }
        blocks.put(x, bottom, z, Blocks.CAVE_VINES.getDefaultState().with(CaveVines.BERRIES, random.nextBoolean()).with(CaveVinesHeadBlock.AGE, 25));
    }
}

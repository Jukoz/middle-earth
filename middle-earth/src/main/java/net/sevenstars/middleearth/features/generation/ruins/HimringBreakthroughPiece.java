package net.sevenstars.middleearth.features.generation.ruins;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.FluidState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks;

// Where a Catacombs piece lies over a flooded piece of the Drowned Deep, a 3 x 3 of its floor is left rotten over a
// shaft that drops into the water below. Laid after both levels, in the chunk at the middle of their overlap: the first
// spot there whose floor is clear, level and dry, with at least MIN_DEPTH of still water under it, only rock or air
// between, and no fluid in the ring of blocks round the shaft to pour in. Nothing changes when no spot passes
public final class HimringBreakthroughPiece extends StructurePiece {
    public static final StructurePieceType TYPE = (context, nbt) -> new HimringBreakthroughPiece(nbt);
    private static final int MIN_DEPTH = 3;

    private final int split;    // the upper piece's lowest y: the floor is looked for at or above it

    HimringBreakthroughPiece(BlockBox overlap, int split) {
        super(TYPE, 0, overlap);
        this.split = split;
    }

    private HimringBreakthroughPiece(NbtCompound nbt) {
        super(TYPE, nbt);
        this.split = nbt.getInt("split", boundingBox.getMinY());
    }

    public static void register() {
        Registry.register(Registries.STRUCTURE_PIECE, MiddleEarth.id("himring_breakthrough"), TYPE);
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("split", split);
    }

    @Override
    public void generate(StructureWorldAccess world, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator, Random random, BlockBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        BlockPos middle = boundingBox.getCenter();
        if (!chunkBox.contains(middle.getX(), chunkBox.getMinY(), middle.getZ())) return;
        // the shaft and the ring checked round it stay inside this chunk
        int x0 = Math.max(boundingBox.getMinX(), chunkBox.getMinX() + 1) + 1, x1 = Math.min(boundingBox.getMaxX(), chunkBox.getMaxX() - 1) - 1;
        int z0 = Math.max(boundingBox.getMinZ(), chunkBox.getMinZ() + 1) + 1, z1 = Math.min(boundingBox.getMaxZ(), chunkBox.getMaxZ() - 1) - 1;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int floor = floorAt(world, x, z);
                if (floor == Integer.MIN_VALUE) continue;
                int water = waterUnder(world, x, z, floor);
                if (water == Integer.MIN_VALUE) continue;
                if (!square(world, x, z, floor, water) || !sealed(world, x, z, floor, water)) continue;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos.Mutable at = new BlockPos.Mutable(x + dx, floor, z + dz);
                        world.setBlockState(at, RuinTrapBlocks.ROTTEN_FLOOR.getDefaultState(), 2);
                        for (int y = floor - 1; y > water; y--) world.setBlockState(at.setY(y), Blocks.AIR.getDefaultState(), 2);
                    }
                }
                return;
            }
        }
    }

    // the highest walkable floor in the upper piece: a full block with two blocks of air over it
    private int floorAt(StructureWorldAccess world, int x, int z) {
        BlockPos.Mutable at = new BlockPos.Mutable(x, 0, z);
        for (int y = boundingBox.getMaxY() - 2; y >= split; y--) {
            BlockState floor = world.getBlockState(at.setY(y));
            if (floor.isFullCube(world, at) && world.getBlockState(at.setY(y + 1)).isAir() && world.getBlockState(at.setY(y + 2)).isAir()) return y;
        }
        return Integer.MIN_VALUE;
    }

    // the top of the water under the floor, when only rock or air lies between and it is deep enough
    private int waterUnder(StructureWorldAccess world, int x, int z, int floor) {
        BlockPos.Mutable at = new BlockPos.Mutable(x, 0, z);
        for (int y = floor - 1; y >= boundingBox.getMinY(); y--) {
            BlockState state = world.getBlockState(at.setY(y));
            if (stillWater(state.getFluidState())) {
                for (int d = 1; d < MIN_DEPTH; d++) {
                    if (y - d < boundingBox.getMinY() || !stillWater(world.getFluidState(at.setY(y - d)))) return Integer.MIN_VALUE;
                }
                return y;
            }
            if (!state.isAir() && (state.hasBlockEntity() || !state.isFullCube(world, at) || !state.getFluidState().isEmpty())) return Integer.MIN_VALUE;
        }
        return Integer.MIN_VALUE;
    }

    // still water, the passages' currents and waterlogged blocks included
    private static boolean stillWater(FluidState fluid) {
        return fluid.isIn(FluidTags.WATER) && fluid.isStill();
    }

    // nothing liquid in the ring round the shaft, between the floor and the water
    private boolean sealed(StructureWorldAccess world, int x, int z, int floor, int water) {
        BlockPos.Mutable at = new BlockPos.Mutable();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                for (int y = water + 1; y < floor; y++) {
                    if (!world.getFluidState(at.set(x + dx, y, z + dz)).isEmpty()) return false;
                }
            }
        }
        return true;
    }

    private boolean square(StructureWorldAccess world, int x, int z, int floor, int water) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (floorAt(world, x + dx, z + dz) != floor || waterUnder(world, x + dx, z + dz, floor) != water) return false;
            }
        }
        return true;
    }
}

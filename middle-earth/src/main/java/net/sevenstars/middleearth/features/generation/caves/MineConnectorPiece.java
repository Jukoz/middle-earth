package net.sevenstars.middleearth.features.generation.caves;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StairsBlock;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.List;

// A hewn passage that joins two parts of a mine the jigsaw growth left apart: three wide, three high, along a path of
// cells one block apart, floored with the local dwarven tiles and a tile stair wherever the floor steps up or down.
public final class MineConnectorPiece extends StructurePiece {
    public static final StructurePieceType TYPE = (context, nbt) -> new MineConnectorPiece(nbt);
    private static final int HEADROOM = 4; // carved above the floor block, one more than a corridor for the stairs

    // x, floor y, z, stair facing (-1 for a flat cell) per cell
    private final int[] cells;

    public MineConnectorPiece(List<int[]> path) {
        super(TYPE, 0, boxOf(path));
        this.cells = new int[path.size() * 4];
        for (int i = 0; i < path.size(); i++) System.arraycopy(path.get(i), 0, cells, i * 4, 4);
    }

    private MineConnectorPiece(NbtCompound nbt) {
        super(TYPE, nbt);
        this.cells = nbt.getIntArray("cells").orElse(new int[0]);
    }

    public static void register() {
        Registry.register(Registries.STRUCTURE_PIECE, MiddleEarth.id("mine_connector"), TYPE);
    }

    private static BlockBox boxOf(List<int[]> path) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (int[] cell : path) {
            minX = Math.min(minX, cell[0] - 1);
            maxX = Math.max(maxX, cell[0] + 1);
            minY = Math.min(minY, cell[1]);
            maxY = Math.max(maxY, cell[1] + HEADROOM);
            minZ = Math.min(minZ, cell[2] - 1);
            maxZ = Math.max(maxZ, cell[2] + 1);
        }
        return new BlockBox(minX, minY, minZ, maxX, maxY, maxZ);
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putIntArray("cells", cells);
    }

    @Override
    public void generate(StructureWorldAccess world, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator, Random random, BlockBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockState air = Blocks.AIR.getDefaultState();
        BlockPos centre = new BlockPos(chunkPos.getCenterX(), cells.length > 1 ? cells[1] : 0, chunkPos.getCenterZ());
        LongbeardMineDressProcessor.Family family = LongbeardMineDressProcessor.Family.at(world, centre);
        BlockState floor = family.state(family.floor());
        BlockState stair = family.state(family.stairs());
        // air first, so a stair cell's floor is not carved away by its neighbour's headroom
        for (int i = 0; i < cells.length; i += 4) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int y = 1; y <= HEADROOM; y++) {
                        pos.set(cells[i] + dx, cells[i + 1] + y, cells[i + 2] + dz);
                        if (chunkBox.contains(pos) && !isFloor(pos)) world.setBlockState(pos, air, 2);
                    }
                }
            }
        }
        for (int i = 0; i < cells.length; i += 4) {
            BlockState block = cells[i + 3] < 0 ? floor : stair.with(StairsBlock.FACING, Direction.fromHorizontalQuarterTurns(cells[i + 3]));
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    pos.set(cells[i] + dx, cells[i + 1], cells[i + 2] + dz);
                    if (chunkBox.contains(pos) && !isFloor(pos.up())) world.setBlockState(pos, block, 2);
                }
            }
        }
    }

    // true when a cell of the path has its floor block here (headroom never cuts it, nor a lower cell's floor overlays it)
    private boolean isFloor(BlockPos pos) {
        for (int i = 0; i < cells.length; i += 4) {
            if (Math.abs(cells[i] - pos.getX()) <= 1 && Math.abs(cells[i + 2] - pos.getZ()) <= 1 && cells[i + 1] == pos.getY()) return true;
        }
        return false;
    }
}

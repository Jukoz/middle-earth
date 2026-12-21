package net.sevenstars.middleearth.features.generation.caves;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.state.property.Properties;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.HashSet;
import java.util.Set;

// The shaft from a fortress's mine entrance down to the hub of its mine: the room's floor hole is carried straight down
// through the rock, lined with the local dwarven brick, and the room's ladder runs on down the same column to the hub floor
// against a wall that stays solid all the way. Placed after the room and the hub, so it cuts through the hub's roof.
public final class MineShaftPiece extends StructurePiece {
    public static final StructurePieceType TYPE = (context, nbt) -> new MineShaftPiece(nbt);
    private static final int REACH = 2; // the hole lies within this far of the plug

    private final BlockPos plug;
    private final int footY; // standing height in the hub
    private final long[] hole; // the hole's columns (y 0)
    private final BlockPos ladder; // the room's lowest ladder
    private final Direction ladderFacing;
    private final Identifier ladderBlock;

    public MineShaftPiece(BlockPos plug, int footY, long[] hole, BlockPos ladder, Direction ladderFacing, Identifier ladderBlock) {
        super(TYPE, 0, new BlockBox(plug.getX() - REACH - 1, footY, plug.getZ() - REACH - 1, plug.getX() + REACH + 1, plug.getY(), plug.getZ() + REACH + 1));
        this.plug = plug;
        this.footY = footY;
        this.hole = hole;
        this.ladder = ladder;
        this.ladderFacing = ladderFacing;
        this.ladderBlock = ladderBlock;
    }

    private MineShaftPiece(NbtCompound nbt) {
        super(TYPE, nbt);
        this.plug = BlockPos.fromLong(nbt.getLong("plug", 0L));
        this.footY = nbt.getInt("foot", plug.getY());
        this.hole = nbt.getLongArray("hole").orElse(new long[]{BlockPos.asLong(plug.getX(), 0, plug.getZ())});
        this.ladder = BlockPos.fromLong(nbt.getLong("ladder", plug.asLong()));
        this.ladderFacing = Direction.fromHorizontalQuarterTurns(nbt.getInt("ladder_facing", 0));
        this.ladderBlock = Identifier.tryParse(nbt.getString("ladder_block", "minecraft:ladder"));
    }

    public static void register() {
        Registry.register(Registries.STRUCTURE_PIECE, MiddleEarth.id("mine_shaft"), TYPE);
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putLong("plug", plug.asLong());
        nbt.putInt("foot", footY);
        nbt.putLongArray("hole", hole);
        nbt.putLong("ladder", ladder.asLong());
        nbt.putInt("ladder_facing", ladderFacing.getHorizontalQuarterTurns());
        nbt.putString("ladder_block", ladderBlock.toString());
    }

    @Override
    public void generate(StructureWorldAccess world, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator, Random random, BlockBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        Set<Long> columns = new HashSet<>();
        for (long column : hole) columns.add(column);
        columns.add(BlockPos.asLong(ladder.getX(), 0, ladder.getZ()));
        BlockPos wall = ladder.offset(ladderFacing.getOpposite());
        BlockPos.Mutable pos = new BlockPos.Mutable();
        LongbeardMineDressProcessor.Family family = LongbeardMineDressProcessor.Family.at(world, new BlockPos(chunkPos.getCenterX(), plug.getY(), chunkPos.getCenterZ()));
        BlockState lining = family.state(family.bricks());
        BlockState air = Blocks.AIR.getDefaultState();
        BlockState rung = ladderState();
        for (int y = plug.getY(); y >= footY; y--) {
            boolean inRock = y < plug.getY() && y > footY + 3; // between the room's bottom layer and the hub's roof
            for (int dx = -REACH - 1; dx <= REACH + 1; dx++) {
                for (int dz = -REACH - 1; dz <= REACH + 1; dz++) {
                    pos.set(plug.getX() + dx, y, plug.getZ() + dz);
                    if (!chunkBox.contains(pos)) continue;
                    long column = BlockPos.asLong(pos.getX(), 0, pos.getZ());
                    boolean isLadder = pos.getX() == ladder.getX() && pos.getZ() == ladder.getZ();
                    boolean isWall = pos.getX() == wall.getX() && pos.getZ() == wall.getZ();
                    if (isWall && y < ladder.getY()) {
                        world.setBlockState(pos, lining, 2);
                    } else if (isLadder && y <= ladder.getY()) {
                        // the room's lowest rung too, so nothing between it and the shaft's can break the ladder
                        world.setBlockState(pos, rung, 2);
                    } else if (columns.contains(column)) {
                        world.setBlockState(pos, air, 2);
                    } else if (inRock && touches(columns, pos.getX(), pos.getZ())) {
                        world.setBlockState(pos, lining, 2);
                    }
                }
            }
        }
    }

    private BlockState ladderState() {
        Block block = Registries.BLOCK.get(ladderBlock);
        BlockState state = block.getDefaultState();
        if (state.contains(Properties.HORIZONTAL_FACING)) state = state.with(Properties.HORIZONTAL_FACING, ladderFacing);
        if (state.contains(Properties.BLOCK_FACE)) state = state.with(Properties.BLOCK_FACE, net.minecraft.block.enums.BlockFace.WALL);
        return state;
    }

    // a cell next to the shaft gets a lining block
    private static boolean touches(Set<Long> columns, int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (columns.contains(BlockPos.asLong(x + dx, 0, z + dz))) return true;
            }
        }
        return false;
    }
}

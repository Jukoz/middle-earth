package net.sevenstars.middleearth.features.entjars;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.fluid.Fluids;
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
import net.sevenstars.middleearth.features.generation.chunkgen.FittedPiece;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;

// The Ent-house, laid out in local coordinates with the back wall toward +x, then turned a random quarter.
//  bay     a round levelled floor of mossy stone under moss, so no tree takes root in it
//  wall    a stone bank around the back half, grassed on top
//  spring  water from a notch at the top of the wall falls into a stone-rimmed basin
//  table   a stone table at Ent height in the middle
//  boughs  beech boughs from the wall top roofing the back half; jars by the basin stand under them (deep-root),
//          jars at the front stand in the open (clear-spring)
// Every choice is a hash of the position, so each chunk of a house builds the same house.
public final class EntHousePiece extends StructurePiece implements FittedPiece {
    public static final StructurePieceType TYPE = (context, nbt) -> new EntHousePiece(nbt);
    private static final int FIT_MARGIN = 11;

    private final BlockPos center;
    private final int turn;
    private final boolean great;

    EntHousePiece(BlockPos center, int turn, boolean great) {
        super(TYPE, 0, box(center, great));
        this.center = center;
        this.turn = turn;
        this.great = great;
    }

    private EntHousePiece(NbtCompound nbt) {
        super(TYPE, nbt);
        this.center = BlockPos.fromLong(nbt.getLong("center", 0L));
        this.turn = nbt.getInt("turn", 0);
        this.great = nbt.getBoolean("great", false);
    }

    static void register() {
        Registry.register(Registries.STRUCTURE_PIECE, MiddleEarth.id("ent_house"), TYPE);
    }

    static int radius(boolean great) {
        return great ? 13 : 8;
    }

    private int r() {
        return radius(great);
    }

    private int wallHeight() {
        return great ? 8 : 5;
    }

    private static BlockBox box(BlockPos c, boolean great) {
        int reach = radius(great) + 4 + FIT_MARGIN;
        return new BlockBox(c.getX() - reach, c.getY() - 10, c.getZ() - reach, c.getX() + reach, c.getY() + (great ? 8 : 5) + 8, c.getZ() + reach);
    }

    static int terrainTop(int x, int z) {
        return (int) (MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x, z));
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putLong("center", center.asLong());
        nbt.putInt("turn", turn);
        nbt.putBoolean("great", great);
    }

    @Override
    public BlockBox terrainFit() {
        int r = r() + 1;
        return new BlockBox(center.getX() - r, center.getY() - 1, center.getZ() - r, center.getX() + r, center.getY() - 1, center.getZ() + r);
    }

    // local layout offsets back into the world
    private int wx(int ax, int az) {
        return center.getX() + switch (turn & 3) { case 1 -> -az; case 2 -> -ax; case 3 -> az; default -> ax; };
    }

    private int wz(int ax, int az) {
        return center.getZ() + switch (turn & 3) { case 1 -> ax; case 2 -> -az; case 3 -> -ax; default -> az; };
    }

    private double rand(int x, int y, int z, int salt) {
        long h = center.asLong() ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L) ^ (salt * 0x27D4EB2F165667C5L);
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    private static BlockState block(String id) {
        return Registries.BLOCK.get(Identifier.of(id.contains(":") ? id : MiddleEarth.MOD_ID + ":" + id)).getDefaultState();
    }

    private BlockState stone(int x, int y, int z) {
        double r = rand(x, y, z, 3);
        return r < 0.35 ? Blocks.MOSSY_COBBLESTONE.getDefaultState() : r < 0.55 ? Blocks.ANDESITE.getDefaultState() : Blocks.STONE.getDefaultState();
    }

    private void set(StructureWorldAccess world, BlockBox chunkBox, int ax, int y, int az, BlockState state) {
        int x = wx(ax, az), z = wz(ax, az);
        if (chunkBox.contains(x, y, z)) world.setBlockState(new BlockPos(x, y, z), state, 2);
    }

    @Override
    public void generate(StructureWorldAccess world, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator, Random random, BlockBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        int f = center.getY();
        int r = r(), h = wallHeight();
        int reach = r + 4;
        for (int ax = -reach; ax <= reach; ax++) {
            for (int az = -reach; az <= reach; az++) {
                int x = wx(ax, az), z = wz(ax, az);
                if (x < chunkBox.getMinX() || x > chunkBox.getMaxX() || z < chunkBox.getMinZ() || z > chunkBox.getMaxZ()) continue;
                double d = Math.sqrt(ax * ax + az * az);
                boolean back = ax > -2;
                if (back && d >= r && d <= r + 3) wall(world, chunkBox, ax, az, x, z, f, h, d - r);
                else if (d < r) bay(world, chunkBox, ax, az, x, z, f, h);
            }
        }
        spring(world, chunkBox, f, h);
        table(world, chunkBox, f);
        boughs(world, chunkBox, f, h);
        jars(world, chunkBox, f);
    }

    private void bay(StructureWorldAccess world, BlockBox chunkBox, int ax, int az, int x, int z, int f, int h) {
        BlockState floor = rand(x, f - 1, z, 5) < 0.5 ? Blocks.MOSSY_COBBLESTONE.getDefaultState() : Blocks.STONE.getDefaultState();
        set(world, chunkBox, ax, f - 1, az, floor);
        for (int y = f; y <= f + h + 6; y++) set(world, chunkBox, ax, y, az, Blocks.AIR.getDefaultState());
        if (rand(x, f, z, 7) < 0.55) set(world, chunkBox, ax, f, az, Blocks.MOSS_CARPET.getDefaultState());
    }

    // the bank stands full height at the back and falls away toward the open front; its outer edge slopes down
    private void wall(StructureWorldAccess world, BlockBox chunkBox, int ax, int az, int x, int z, int f, int h, double out) {
        double side = Math.max(0, 1 - Math.max(0, -ax + 2) / (double) r());
        int top = f - 1 + (int) Math.round((h - out) * (0.55 + 0.45 * side));
        top = Math.max(top, f);
        int ground = terrainTop(x, z);
        for (int y = Math.min(ground, f - 1); y < top; y++) set(world, chunkBox, ax, y, az, stone(x, y, z));
        set(world, chunkBox, ax, top, az, Blocks.GRASS_BLOCK.getDefaultState());
        for (int y = top + 1; y <= f + h + 6; y++) set(world, chunkBox, ax, y, az, Blocks.AIR.getDefaultState());
    }

    // a notch at the top of the back wall lets the spring out; it falls into the rimmed basin below
    private void spring(StructureWorldAccess world, BlockBox chunkBox, int f, int h) {
        int r = r();
        int top = f - 1 + h;
        int bx = r - 2;
        int half = great ? 2 : 1;
        for (int ax = bx - half - 1; ax <= bx + half + 1; ax++) {
            for (int az = -half - 1; az <= half + 1; az++) {
                boolean rim = ax == bx - half - 1 || ax == bx + half + 1 || Math.abs(az) == half + 1;
                set(world, chunkBox, ax, f - 1, az, Blocks.STONE.getDefaultState());
                set(world, chunkBox, ax, f, az, rim ? Blocks.MOSSY_COBBLESTONE.getDefaultState() : Blocks.WATER.getDefaultState());
            }
        }
        set(world, chunkBox, r, top, 0, Blocks.WATER.getDefaultState());
        set(world, chunkBox, r, top + 1, 0, Blocks.AIR.getDefaultState());
        set(world, chunkBox, r, top, 1, Blocks.STONE.getDefaultState());
        set(world, chunkBox, r, top, -1, Blocks.STONE.getDefaultState());
        set(world, chunkBox, r + 1, top, 0, Blocks.STONE.getDefaultState());
        BlockState falling = Blocks.WATER.getDefaultState().with(Properties.LEVEL_15, 8);
        for (int y = f + 1; y <= top; y++) set(world, chunkBox, r - 1, y, 0, falling);
        int x = wx(r - 1, 0), z = wz(r - 1, 0);
        if (chunkBox.contains(x, top, z)) world.scheduleFluidTick(new BlockPos(x, top, z), Fluids.WATER, 1);
    }

    // a stone table at Ent height: wall legs and a slab top
    private void table(StructureWorldAccess world, BlockBox chunkBox, int f) {
        int halfX = great ? 2 : 1, halfZ = 1;
        int cx = great ? -2 : -1;
        BlockState leg = Blocks.MOSSY_STONE_BRICK_WALL.getDefaultState();
        BlockState top = Blocks.SMOOTH_STONE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int ax = cx - halfX; ax <= cx + halfX; ax++) {
            for (int az = -halfZ; az <= halfZ; az++) {
                boolean corner = (ax == cx - halfX || ax == cx + halfX) && Math.abs(az) == halfZ;
                set(world, chunkBox, ax, f, az, corner ? leg : Blocks.AIR.getDefaultState());
                set(world, chunkBox, ax, f + 1, az, top);
            }
        }
    }

    // beech boughs from the back wall's top lean in over the back half, with leaves over them
    private void boughs(StructureWorldAccess world, BlockBox chunkBox, int f, int h) {
        int r = r();
        BlockState log = block("beech_log");
        BlockState leaves = block("beech_leaves");
        if (leaves.contains(LeavesBlock.PERSISTENT)) leaves = leaves.with(LeavesBlock.PERSISTENT, true);
        int y0 = f + h;
        int count = great ? 5 : 3;
        for (int b = 0; b < count; b++) {
            double angle = Math.PI * (b + 0.5) / count - Math.PI / 2;
            double sx = (r + 2) * Math.cos(angle), sz = (r + 2) * Math.sin(angle);
            double ex = 2 * Math.cos(angle), ez = 2 * Math.sin(angle);
            Direction.Axis axis = Math.abs(sx - ex) >= Math.abs(sz - ez) ? localAxis(Direction.Axis.X) : localAxis(Direction.Axis.Z);
            int steps = r;
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps;
                int ax = (int) Math.round(sx + (ex - sx) * t), az = (int) Math.round(sz + (ez - sz) * t);
                set(world, chunkBox, ax, y0 + (int) Math.round(t * 1.5), az, log.contains(Properties.AXIS) ? log.with(Properties.AXIS, axis) : log);
            }
        }
        for (int ax = 0; ax <= r + 2; ax++) {
            for (int az = -r - 2; az <= r + 2; az++) {
                double d = Math.sqrt(ax * ax + az * az);
                if (d > r + 1.5) continue;
                int x = wx(ax, az), z = wz(ax, az);
                for (int y = y0 + 1; y <= y0 + 3; y++) {
                    double keep = y == y0 + 2 ? 0.9 : 0.55;
                    if (ax < 2) keep *= 0.5;
                    if (rand(x, y, z, 13) < keep && chunkBox.contains(x, y, z) && world.getBlockState(new BlockPos(x, y, z)).isAir())
                        world.setBlockState(new BlockPos(x, y, z), leaves, 2);
                }
            }
        }
    }

    private Direction.Axis localAxis(Direction.Axis local) {
        return (turn & 1) == 0 ? local : local == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
    }

    // jars set into the basin rim stand in shade; the front ones stand in the open. Some are found already brewed.
    private void jars(StructureWorldAccess world, BlockBox chunkBox, int f) {
        int bx = r() - 2;
        int half = great ? 2 : 1;
        jar(world, chunkBox, bx - half, -half - 1, f, EntJarBlock.Content.DEEP_ROOT);
        jar(world, chunkBox, bx - half, half + 1, f, EntJarBlock.Content.DEEP_ROOT);
        if (great) jar(world, chunkBox, bx - half - 1, 0, f, EntJarBlock.Content.DEEP_ROOT);
        int front = -r() + 3;
        jar(world, chunkBox, front, -3, f, EntJarBlock.Content.CLEAR_SPRING);
        jar(world, chunkBox, front, 3, f, EntJarBlock.Content.CLEAR_SPRING);
        if (great) jar(world, chunkBox, front - 1, 0, f, EntJarBlock.Content.CLEAR_SPRING);
    }

    private void jar(StructureWorldAccess world, BlockBox chunkBox, int ax, int az, int f, EntJarBlock.Content draught) {
        int x = wx(ax, az), z = wz(ax, az);
        double roll = rand(x, f, z, 17);
        BlockState state = EntJars.ENT_JAR.getDefaultState();
        if (roll < 0.5) state = state.with(EntJarBlock.CONTENT, draught).with(EntJarBlock.LEVEL, 2 + (int) (roll * 6));
        else state = state.with(EntJarBlock.LEVEL, (int) ((roll - 0.5) * 6));
        set(world, chunkBox, ax, f - 1, az, Blocks.STONE.getDefaultState());
        set(world, chunkBox, ax, f, az, state);
    }
}

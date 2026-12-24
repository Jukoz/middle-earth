package net.sevenstars.middleearth.features.generation.ruins;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;

// Shared tools of the code-built island ruins: block lookup by id, position hashes that give the same answer in every
// chunk a ruin crosses, weathering (cracked and mossy variants where the stone set has them), and writes clipped to
// the chunk being generated.
final class RuinKit {
    private final StructureWorldAccess world;
    private final BlockBox chunkBox;
    private final long seed;

    RuinKit(StructureWorldAccess world, BlockBox chunkBox, long seed) {
        this.world = world;
        this.chunkBox = chunkBox;
        this.seed = seed;
    }

    StructureWorldAccess world() {
        return world;
    }

    static BlockState block(String id) {
        return Registries.BLOCK.get(Identifier.of(id.contains(":") ? id : MiddleEarth.MOD_ID + ":" + id)).getDefaultState();
    }

    static boolean exists(String id) {
        return Registries.BLOCK.containsId(Identifier.of(id.contains(":") ? id : MiddleEarth.MOD_ID + ":" + id));
    }

    static RegistryKey<LootTable> loot(String path) {
        return RegistryKey.of(RegistryKeys.LOOT_TABLE, MiddleEarth.id(path));
    }

    // the top solid block of the untouched terrain
    static int terrainTop(int x, int z) {
        return (int) (MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x, z));
    }

    // the top solid block as generated, levelled pads included; outside this chunk, the untouched terrain
    int ground(int x, int z) {
        if (x < chunkBox.getMinX() || x > chunkBox.getMaxX() || z < chunkBox.getMinZ() || z > chunkBox.getMaxZ()) return terrainTop(x, z);
        return world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, x, z) - 1;
    }

    double rand(int x, int y, int z, int salt) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L) ^ (salt * 0x27D4EB2F165667C5L);
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    // smooth 0..1 noise around a loop of the given number of steps, for eroding ring walls
    double loopNoise(double turn, int steps, int salt) {
        double t = (turn - Math.floor(turn)) * steps;
        int i = (int) Math.floor(t);
        double f = t - i;
        f = f * f * (3 - 2 * f);
        return rand(i % steps, 0, 0, salt) * (1 - f) + rand((i + 1) % steps, 0, 0, salt) * f;
    }

    // the base block, or its cracked_ / mossy_ form where one exists
    BlockState weathered(String base, int x, int y, int z, double crack, double moss) {
        double r = rand(x, y, z, 11);
        if (r < moss && exists("mossy_" + base)) return block("mossy_" + base);
        if (r < moss + crack && exists("cracked_" + base)) return block("cracked_" + base);
        return block(base);
    }

    boolean inChunk(int x, int y, int z) {
        return chunkBox.contains(x, y, z);
    }

    void set(int x, int y, int z, BlockState state) {
        if (chunkBox.contains(x, y, z)) world.setBlockState(new BlockPos(x, y, z), state, 2);
    }

    void clear(int x, int y, int z) {
        set(x, y, z, Blocks.AIR.getDefaultState());
    }

    void statue(int x, int y, int z, String id, Direction facing) {
        BlockState state = block(id).with(Properties.HORIZONTAL_FACING, facing);
        set(x, y, z, state.with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
        set(x, y + 1, z, state.with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
    }

    void chest(int x, int y, int z, Direction facing, RegistryKey<LootTable> loot) {
        if (!chunkBox.contains(x, y, z)) return;
        BlockPos pos = new BlockPos(x, y, z);
        world.setBlockState(pos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing), 2);
        if (world.getBlockEntity(pos) instanceof ChestBlockEntity chest) chest.setLootTable(loot, seed ^ pos.asLong());
    }

    // a suspicious block (sand or gravel) with its archaeology table, to brush out
    void find(int x, int y, int z, boolean sand, String table) {
        if (!chunkBox.contains(x, y, z)) return;
        BlockPos pos = new BlockPos(x, y, z);
        world.setBlockState(pos, (sand ? Blocks.SUSPICIOUS_SAND : Blocks.SUSPICIOUS_GRAVEL).getDefaultState(), 2);
        if (world.getBlockEntity(pos) instanceof net.minecraft.block.entity.BrushableBlockEntity brushable)
            brushable.setLootTable(loot("archaeology/" + table), seed ^ pos.asLong());
    }

    // a dig spot of the given buried ground, rolling the site's finds table
    void find(int x, int y, int z, net.minecraft.block.Block buried, String site) {
        if (!chunkBox.contains(x, y, z)) return;
        BlockPos pos = new BlockPos(x, y, z);
        RuinRemnants.place(world, pos, buried, RuinRemnants.groundTable(site), seed ^ pos.asLong());
    }

    // a heap of the site's leavings lying on the floor, of a kind picked by position
    void heap(int x, int y, int z, String site) {
        if (!chunkBox.contains(x, y, z)) return;
        RuinRemnants.Kind kind = RuinRemnants.heap(site, rand(x, y, z, 53));
        if (kind == null) return;
        BlockPos pos = new BlockPos(x, y, z);
        RuinRemnants.place(world, pos, kind.block(), RuinRemnants.heapTable(site, kind), seed ^ pos.asLong());
    }

    // between min and max of the candidate cells (local x,z pairs), picked by hash of the ruin's seed alone, so every
    // chunk of the ruin agrees on them
    static java.util.Set<Long> pickSpots(java.util.List<int[]> candidates, long ruinSeed, int min, int max) {
        RuinKit k = new RuinKit(null, null, ruinSeed);
        candidates.sort(java.util.Comparator.comparingDouble(c -> k.rand(c[0], 0, c[1], 97)));
        int n = Math.min(candidates.size(), min + (int) (k.rand(0, 1, 0, 98) * (max - min + 1)));
        java.util.Set<Long> spots = new java.util.HashSet<>();
        for (int i = 0; i < n; i++) spots.add(spotKey(candidates.get(i)[0], candidates.get(i)[1]));
        return spots;
    }

    static long spotKey(int ax, int az) {
        return ((long) ax << 32) ^ (az & 0xFFFFFFFFL);
    }

    // fills from the terrain up to the given top, so a ruin's footing never floats
    void footing(int x, int z, int top, int maxDepth, String stone) {
        int ground = ground(x, z);
        for (int y = Math.max(ground + 1, top - maxDepth); y <= top; y++) set(x, y, z, weathered(stone, x, y, z, 0.1, 0.1));
    }

    static final String[] STATUES = {"noldorin_statue_aged", "noldorin_statue_cracked", "noldorin_statue_mossy", "noldorin_statue_ruined"};

    String statueVariant(int x, int z) {
        return STATUES[(int) (rand(x, 0, z, 31) * STATUES.length)];
    }
}

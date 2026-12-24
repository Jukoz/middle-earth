package net.sevenstars.middleearth.features.generation.ruins;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.ShapedGround;

// The ground under the Himring fortress. The terrain itself raises the hill (shapeGround): the inner court level on the
// crown, the outer courtyard a few blocks lower, and outside the outer wall a smooth fall back to the island's own
// ground, four times as long as the height it makes up, its foot wandering in and out so it doesn't trace the walls,
// and never built out into the sea. Before the jigsaw pieces are laid on it, this piece clears the courts and gives
// them their stone footing and paving. The walls and buildings themselves come from the templates (HimringAssembler)
public final class HimringFortressPiece extends StructurePiece implements ShapedGround {
    public static final StructurePieceType TYPE = (context, nbt) -> new HimringFortressPiece(nbt);

    static final int CURTAIN = 33;           // outer face of the curtain wall; the inner court is within it
    static final int OUTER_WALL = 66;        // outer face of the outer wall; the outer courtyard lies between
    static final int TERRACE_DROP = 3;
    private static final int CLEAR_ABOVE = 16;
    private static final int FILL_DEPTH = 64;
    private static final int MIN_RUN = 24, MAX_RUN = 64;
    private static final float RAGGEDNESS = 0.2f;
    static final int REACH = OUTER_WALL + Math.round(MAX_RUN * (1 + RAGGEDNESS)) + 2;
    private static final int SHORE_FADE = 4;   // blocks above sea level over which the hill gives way to the shore

    private final BlockPos center;
    private final int floor;
    private final BlockRotation rotation;
    private final float run;

    public HimringFortressPiece(BlockPos center, int floor, BlockRotation rotation, float rise) {
        super(TYPE, 0, new BlockBox(center.getX() - REACH, floor - FILL_DEPTH, center.getZ() - REACH, center.getX() + REACH, floor + CLEAR_ABOVE, center.getZ() + REACH));
        this.center = center;
        this.floor = floor;
        this.rotation = rotation;
        this.run = MathHelper.clamp(4 * rise, MIN_RUN, MAX_RUN);
    }

    private HimringFortressPiece(NbtCompound nbt) {
        super(TYPE, nbt);
        this.center = BlockPos.fromLong(nbt.getLong("center", 0L));
        this.floor = nbt.getInt("floor", center.getY());
        this.rotation = BlockRotation.values()[Math.floorMod(nbt.getInt("rotation", 0), BlockRotation.values().length)];
        this.run = nbt.getFloat("run", MIN_RUN);
    }

    public static void register() {
        Registry.register(Registries.STRUCTURE_PIECE, MiddleEarth.id("himring_fortress"), TYPE);
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putLong("center", center.asLong());
        nbt.putInt("floor", floor);
        nbt.putInt("rotation", rotation.ordinal());
        nbt.putFloat("run", run);
    }

    // octagon distance: the walls run along its level lines
    static double oct(int dx, int dz) {
        int ax = Math.abs(dx), az = Math.abs(dz);
        return Math.max(Math.max(ax, az), (ax + az) / Math.sqrt(2));
    }

    private int terrace() {
        return floor - TERRACE_DROP;
    }

    // inside the outer wall the court levels; outside, a smoothstep from the courtyard's level back to the ground's own,
    // measured from an octagon that rounds into a circle as it goes out
    @Override
    public float shapeGround(int x, int z, float height) {
        int dx = x - center.getX(), dz = z - center.getZ();
        if (Math.abs(dx) > REACH || Math.abs(dz) > REACH) return height;
        double d = oct(dx, dz);
        float level = (d <= CURTAIN ? floor : terrace()) - 1 - MiddleEarthChunkGenerator.DIRT_HEIGHT;
        if (d <= OUTER_WALL) return level;
        double length = run * ragged(dx, dz);
        double round = MathHelper.lerp(MathHelper.clamp((d - OUTER_WALL) / length, 0, 1), d, Math.sqrt((double) dx * dx + dz * dz));
        double s = MathHelper.clamp((round - OUTER_WALL) / length, 0, 1);
        float hold = (float) (1 - s * s * (3 - 2 * s));
        float shore = MathHelper.clamp((MiddleEarthChunkGenerator.DIRT_HEIGHT + height - MiddleEarthChunkGenerator.WATER_HEIGHT) / SHORE_FADE, 0, 1);
        return height + (level - height) * hold * shore;
    }

    private double ragged(int dx, int dz) {
        double a = Math.atan2(dz, dx);
        double phase = (center.asLong() & 1023) / 163.0;
        return 1 + RAGGEDNESS * (0.65 * Math.sin(3 * a + phase) + 0.35 * Math.sin(7 * a + 2.3 * phase));
    }

    @Override
    public void generate(StructureWorldAccess world, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator, Random random, BlockBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        RuinKit kit = new RuinKit(world, chunkBox, world.getSeed() ^ center.asLong());
        for (int x = chunkBox.getMinX(); x <= chunkBox.getMaxX(); x++) {
            for (int z = chunkBox.getMinZ(); z <= chunkBox.getMaxZ(); z++) {
                int dx = x - center.getX(), dz = z - center.getZ();
                if (oct(dx, dz) <= OUTER_WALL) court(kit, x, z, dx, dz);
            }
        }
    }

    // within the outer wall: cleared above the court levels, a stone footing below, paving on top
    private void court(RuinKit kit, int x, int z, int dx, int dz) {
        int top = RuinKit.terrainTop(x, z);
        boolean court = oct(dx, dz) <= CURTAIN;
        int level = court ? floor : terrace();
        for (int y = level; y <= Math.max(top, floor + CLEAR_ABOVE); y++) kit.clear(x, y, z);
        for (int y = Math.max(top + 1, level - FILL_DEPTH); y < level - 1; y++) kit.set(x, y, z, RuinKit.block("cobbled_gneiss"));
        kit.set(x, level - 1, z, court ? courtFloor(kit, x, z) : yardFloor(kit, x, z));
    }

    private BlockState courtFloor(RuinKit kit, int x, int z) {
        double r = kit.rand(x, floor, z, 3);
        if (r < 0.22) return Blocks.GRASS_BLOCK.getDefaultState();
        if (r < 0.3) return Blocks.COARSE_DIRT.getDefaultState();
        if (r < 0.55) return kit.weathered("cobbled_gneiss", x, floor - 1, z, 0, 0.3);
        return kit.weathered("gneiss_tiles", x, floor - 1, z, 0.3, 0.15);
    }

    private BlockState yardFloor(RuinKit kit, int x, int z) {
        double r = kit.rand(x, floor, z, 4);
        if (r < 0.5) return Blocks.GRASS_BLOCK.getDefaultState();
        if (r < 0.62) return Blocks.COARSE_DIRT.getDefaultState();
        if (r < 0.7) return Blocks.GRAVEL.getDefaultState();
        return kit.weathered("cobbled_gneiss", x, terrace() - 1, z, 0, 0.4);
    }
}

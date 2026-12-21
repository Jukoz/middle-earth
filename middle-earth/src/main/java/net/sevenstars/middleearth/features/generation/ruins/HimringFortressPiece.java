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
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.MiddleEarth;

// The ground under the Himring fortress, shaped to the hill before the jigsaw pieces are laid on it: the inner court
// levelled on the crown, the outer courtyard a few blocks lower, both on a stone fill, and an earth skirt down the slope
// outside the outer wall (with a level lane before the outer gate) easing back into the hill's own ground. The walls
// and buildings themselves come from the templates (HimringAssembler); this piece is listed first so they land on it
public final class HimringFortressPiece extends StructurePiece {
    public static final StructurePieceType TYPE = (context, nbt) -> new HimringFortressPiece(nbt);

    static final int CURTAIN = 33;           // outer face of the curtain wall; the inner court is within it
    static final int OUTER_WALL = 66;        // outer face of the outer wall; the outer courtyard lies between
    static final int TERRACE_DROP = 3;
    static final int GATE_X = 12;            // the outer gate, template-local, on the +z side
    private static final int CLEAR_ABOVE = 16;
    private static final int FILL_DEPTH = 64;
    private static final int EASE = 20;
    static final int REACH = OUTER_WALL + EASE;

    private final BlockPos center;
    private final int floor;
    private final BlockRotation rotation;

    public HimringFortressPiece(BlockPos center, int floor, BlockRotation rotation) {
        super(TYPE, 0, new BlockBox(center.getX() - REACH, floor - FILL_DEPTH, center.getZ() - REACH, center.getX() + REACH, floor + CLEAR_ABOVE, center.getZ() + REACH));
        this.center = center;
        this.floor = floor;
        this.rotation = rotation;
    }

    private HimringFortressPiece(NbtCompound nbt) {
        super(TYPE, nbt);
        this.center = BlockPos.fromLong(nbt.getLong("center", 0L));
        this.floor = nbt.getInt("floor", center.getY());
        this.rotation = BlockRotation.values()[Math.floorMod(nbt.getInt("rotation", 0), BlockRotation.values().length)];
    }

    public static void register() {
        Registry.register(Registries.STRUCTURE_PIECE, MiddleEarth.id("himring_fortress"), TYPE);
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putLong("center", center.asLong());
        nbt.putInt("floor", floor);
        nbt.putInt("rotation", rotation.ordinal());
    }

    // octagon distance: the walls run along its level lines
    static double oct(int dx, int dz) {
        int ax = Math.abs(dx), az = Math.abs(dz);
        return Math.max(Math.max(ax, az), (ax + az) / Math.sqrt(2));
    }

    private int terrace() {
        return floor - TERRACE_DROP;
    }

    @Override
    public void generate(StructureWorldAccess world, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator, Random random, BlockBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        RuinKit kit = new RuinKit(world, chunkBox, world.getSeed() ^ center.asLong());
        for (int x = chunkBox.getMinX(); x <= chunkBox.getMaxX(); x++) {
            for (int z = chunkBox.getMinZ(); z <= chunkBox.getMaxZ(); z++) {
                int dx = x - center.getX(), dz = z - center.getZ();
                if (Math.abs(dx) > REACH || Math.abs(dz) > REACH) continue;
                ground(kit, x, z, dx, dz);
            }
        }
    }

    private void ground(RuinKit kit, int x, int z, int dx, int dz) {
        double d = oct(dx, dz);
        int top = RuinKit.terrainTop(x, z);
        if (d > OUTER_WALL) {
            int target = outside(x, z, dx, dz, d);
            for (int y = top + 1; y <= target; y++)
                kit.set(x, y, z, y == target ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.DIRT.getDefaultState());
            if (target < top) {
                for (int y = target + 1; y <= top + 2; y++) kit.clear(x, y, z);
                kit.set(x, target, z, Blocks.GRASS_BLOCK.getDefaultState());
            }
            return;
        }
        boolean court = d <= CURTAIN;
        int level = court ? floor : terrace();
        for (int y = level; y <= Math.max(top, floor + CLEAR_ABOVE); y++) kit.clear(x, y, z);
        for (int y = Math.max(top + 1, level - FILL_DEPTH); y < level - 1; y++) kit.set(x, y, z, RuinKit.block("cobbled_gneiss"));
        kit.set(x, level - 1, z, court ? courtFloor(kit, x, z) : yardFloor(kit, x, z));
    }

    // outside the outer wall: an earth skirt falling 1.5 blocks per block below the courtyard, cut back into a grassy
    // bank rising a block per block above it, both easing back to the hill's own ground over the last EASE blocks
    private int outside(int x, int z, int dx, int dz, double d) {
        int top = RuinKit.terrainTop(x, z);
        BlockPos local = toLocal(dx, dz);
        double lane = local.getZ() > 0 && Math.abs(local.getX() - GATE_X) <= 2 ? Math.max(OUTER_WALL, d - 5) : d;
        int shaped = Math.max(skirt(lane), Math.min(top, cutLine(lane)));
        double ease = Math.max(0, Math.min(1, (Math.max(Math.abs(dx), Math.abs(dz)) - OUTER_WALL - 2) / (double) (EASE - 2)));
        return (int) Math.round(shaped + (top - shaped) * ease);
    }

    // world offset from the centre back into the template's own frame, which the gate is placed in
    private BlockPos toLocal(int dx, int dz) {
        BlockRotation back = switch (rotation) {
            case CLOCKWISE_90 -> BlockRotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> BlockRotation.CLOCKWISE_90;
            default -> rotation;
        };
        return new BlockPos(dx, 0, dz).rotate(back);
    }

    private int cutLine(double d) {
        return terrace() - 1 + (int) Math.round(d - OUTER_WALL);
    }

    private int skirt(double d) {
        return (int) (terrace() - 1 - (d - OUTER_WALL) * 1.5);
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

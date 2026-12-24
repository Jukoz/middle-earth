package net.sevenstars.middleearth.features.generation.ruins;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.text.Text;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;
import net.minecraft.storage.NbtReadView;
import net.minecraft.util.ErrorReporter;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.state.property.Properties;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.util.math.BlockBox;
import net.sevenstars.middleearth.features.generation.chunkgen.FittedPiece;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.MiddleEarth;

// The smaller First Age ruins of Tol Fuin and its shores, one builder per kind:
//  watch_tower   a round Noldorin watch-tower of Dorthonion in grey gneiss, worn to an uneven stump
//  aeluin_shrine Tarn Aeluin: a small tarn ringed by pale calcite stones, its statue still clean (Melian's blessing)
//  fuin_camp     an overgrown Noldorin camp of the Siege, swallowed by Taur-nu-Fuin: broken gneiss ring wall, tent
//                platforms, a dead hearth, pines grown through it and the bones of the orcs who overran it
//  sunken_ruin   a drowned hall of the Havens of Sirion in white calcite: colonnade, an arch, a stepped dais, seagrass
//                and kelp, finds in the sand
//  hapless_stone the Stone of the Hapless on Tol Morwen: grave stones of Túrin and Morwen, Nienor named with her brother
//  eregion_ruin  a Second Age hall of the Mirdain at Ost-in-Edhil in the local limestone, burned by Sauron, holly overgrown
// Layouts are turned a random quarter, and every choice is a hash of the position.
public final class IslandRuinPiece extends StructurePiece implements FittedPiece {
    public static final StructurePieceType TYPE = (context, nbt) -> new IslandRuinPiece(nbt);
    private static final int REACH = 18;
    private static final int FIT_MARGIN = 11; // the chunk generator's adapt margin, plus one

    private final String kind;
    private final BlockPos center;
    private final int turn;
    private volatile java.util.Set<Long> finds;

    public IslandRuinPiece(String kind, BlockPos center, int turn) {
        super(TYPE, 0, new BlockBox(center.getX() - REACH - FIT_MARGIN, center.getY() - 24, center.getZ() - REACH - FIT_MARGIN, center.getX() + REACH + FIT_MARGIN, center.getY() + 20, center.getZ() + REACH + FIT_MARGIN));
        this.kind = kind;
        this.center = center;
        this.turn = turn;
    }

    private IslandRuinPiece(NbtCompound nbt) {
        super(TYPE, nbt);
        this.kind = nbt.getString("kind", "watch_tower");
        this.center = BlockPos.fromLong(nbt.getLong("center", 0L));
        this.turn = nbt.getInt("turn", 0);
    }

    public static void register() {
        Registry.register(Registries.STRUCTURE_PIECE, MiddleEarth.id("island_ruin"), TYPE);
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putString("kind", kind);
        nbt.putLong("center", center.asLong());
        nbt.putInt("turn", turn);
    }

    /** Local half-extents of the levelled pad per kind, null where the ruin follows the ground as it is. */
    static int[] footprint(String kind) {
        return switch (kind) {
            case "eregion_ruin" -> new int[]{-8, 12, -6, 6};
            case "aeluin_shrine" -> new int[]{-15, 15, -15, 15};
            case "watch_tower" -> new int[]{-5, 5, -5, 5};
            case "hapless_stone" -> new int[]{-8, 8, -8, 8};
            default -> null;
        };
    }

    @Override
    public BlockBox terrainFit() {
        int[] f = footprint(kind);
        if (f == null) return null;
        BlockPos a = at(f[0], f[2]), b = at(f[1], f[3]);
        int floor = center.getY();
        return new BlockBox(Math.min(a.getX(), b.getX()), floor - 1, Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), floor - 1, Math.max(a.getZ(), b.getZ()));
    }

    // local coordinates: the layout turned by a quarter per step
    private int lx(int dx, int dz) {
        return switch (turn & 3) { case 1 -> -dz; case 2 -> -dx; case 3 -> dz; default -> dx; };
    }

    private int lz(int dx, int dz) {
        return switch (turn & 3) { case 1 -> dx; case 2 -> -dz; case 3 -> -dx; default -> dz; };
    }

    // a local direction back into the world
    private Direction face(Direction local) {
        Direction d = local;
        for (int i = 0; i < (4 - (turn & 3)) % 4; i++) d = d.rotateYClockwise();
        return d;
    }

    @Override
    public void generate(StructureWorldAccess world, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator, Random random, BlockBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        RuinKit kit = new RuinKit(world, chunkBox, world.getSeed() ^ center.asLong());
        if (finds == null) finds = RuinKit.pickSpots(findCandidates(), world.getSeed() ^ center.asLong(), 4, 7);
        int floor = center.getY();
        for (int x = chunkBox.getMinX(); x <= chunkBox.getMaxX(); x++) {
            for (int z = chunkBox.getMinZ(); z <= chunkBox.getMaxZ(); z++) {
                int dx = x - center.getX(), dz = z - center.getZ();
                if (Math.abs(dx) > REACH || Math.abs(dz) > REACH) continue;
                int ax = lx(dx, dz), az = lz(dx, dz);
                switch (kind) {
                    case "aeluin_shrine" -> shrine(kit, x, z, ax, az, floor);
                    case "fuin_camp" -> camp(kit, x, z, ax, az, floor);
                    case "sunken_ruin" -> sunken(kit, x, z, ax, az, floor);
                    case "eregion_ruin" -> eregion(kit, x, z, ax, az, floor);
                    case "hapless_stone" -> hapless(kit, x, z, ax, az, floor);
                    default -> tower(kit, x, z, ax, az, floor);
                }
            }
        }
        switch (kind) {
            case "aeluin_shrine" -> kit.statue(at(-9, 0).getX(), floor, at(-9, 0).getZ(), "noldorin_statue", face(Direction.EAST));
            case "fuin_camp" -> {
                BlockPos c = at(3, -2);
                kit.chest(c.getX(), kit.ground(c.getX(), c.getZ()) + 1, c.getZ(), face(Direction.WEST), RuinKit.loot("structures/tol_fuin/camp"));
            }
            case "sunken_ruin" -> { }
            case "hapless_stone" -> {
                inscribe(kit, at(-1, -1), floor + 2, "TÚRIN", "TURAMBAR", "DAGNIR", "GLAURUNGA");
                inscribe(kit, at(-1, 0), floor + 2, "", "NIENOR", "NÍNIEL", "");
                inscribe(kit, at(-1, 3), floor + 1, "", "MORWEN", "EDHELWEN", "");
            }
            case "eregion_ruin" -> {
                if (kit.rand(center.getX(), 1, center.getZ(), 67) < 0.3) {
                    BlockPos c = at(-5, 3);
                    kit.chest(c.getX(), floor, c.getZ(), face(Direction.EAST), RuinKit.loot("structures/eregion/hall"));
                }
            }
            default -> {
                if (kit.rand(center.getX(), 0, center.getZ(), 61) < 0.35) kit.chest(center.getX(), floor, center.getZ(), face(Direction.SOUTH), RuinKit.loot("structures/tol_fuin/watch_tower"));
            }
        }
    }

    // the floor cells a brushable find may take, per kind; the stone of the hapless has none
    private java.util.List<int[]> findCandidates() {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        for (int ax = -REACH; ax <= REACH; ax++) {
            for (int az = -REACH; az <= REACH; az++) {
                double r = Math.sqrt(ax * ax + az * az);
                boolean ok = switch (kind) {
                    case "aeluin_shrine" -> ax <= -7 && ax >= -11 && Math.abs(az) <= 2 && !(ax == -9 && az == 0);
                    case "fuin_camp" -> r < 8.5 && !isPine(ax, az) && nearTent(ax, az);
                    case "sunken_ruin" -> Math.abs(ax) <= 11 && Math.abs(az) <= 7 && !(ax >= 5 && ax <= 9 && Math.abs(az) <= 3)
                            && !(Math.abs(az) == 6 && Math.floorMod(ax, 3) == 0) && !(ax == -2 && Math.abs(az) <= 2);
                    case "eregion_ruin" -> Math.abs(ax) < 7 && Math.abs(az) < 5 && !(ax == -5 && (az == -2 || az == 3));
                    case "hapless_stone" -> false;
                    default -> r <= 2.5;
                };
                if (ok) out.add(new int[]{ax, az});
            }
        }
        return out;
    }

    private static boolean nearTent(int ax, int az) {
        for (int[] t : CAMP_TENTS) if (Math.abs(ax - t[0]) <= 1 && Math.abs(az - t[1]) <= 1) return true;
        return false;
    }

    private boolean isFind(int ax, int az) {
        return finds.contains(RuinKit.spotKey(ax, az));
    }

    private BlockPos at(int ax, int az) {
        // inverse of lx/lz
        int dx = switch (turn & 3) { case 1 -> az; case 2 -> -ax; case 3 -> -az; default -> ax; };
        int dz = switch (turn & 3) { case 1 -> -ax; case 2 -> -az; case 3 -> ax; default -> az; };
        return center.add(dx, 0, dz);
    }

    // round tower, outer radius 3.5, door to local south, the stump worn unevenly by angle
    private void tower(RuinKit kit, int x, int z, int ax, int az, int floor) {
        double r = Math.sqrt(ax * ax + az * az);
        if (r <= 4.5) kit.footing(x, z, floor - 1, 12, "cobbled_gneiss");
        if (r <= 2.5) {
            for (int y = floor; y < floor + 16; y++) kit.clear(x, y, z);
            double roll = kit.rand(x, 0, z, 3);
            if (isFind(ax, az)) kit.find(x, floor - 1, z, net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.BURIED_DIRT, "tol_fuin");
            else kit.set(x, floor - 1, z, roll < 0.5 ? Blocks.COARSE_DIRT.getDefaultState() : kit.weathered("gneiss_tiles", x, floor - 1, z, 0.3, 0.3));
            if (!isFind(ax, az) && kit.rand(x, 2, z, 51) < 0.08) kit.heap(x, floor, z, "tol_fuin");
            return;
        }
        if (r <= 3.5) {
            if (az > 0 && Math.abs(ax) <= 0) {
                for (int y = floor; y < floor + 3; y++) kit.clear(x, y, z);
                return;
            }
            double turnAngle = Math.atan2(az, ax) / (2 * Math.PI) + 0.5;
            int h = 3 + (int) Math.round(11 * kit.loopNoise(turnAngle, 10, 7));
            for (int y = floor; y < floor + h; y++) {
                boolean slit = (y - floor) % 5 == 3 && (ax == 0 || az == 0);
                if (slit) kit.clear(x, y, z);
                else kit.set(x, y, z, kit.weathered("gneiss_bricks", x, y, z, 0.25, 0.08 + 0.3 * Math.max(0, 1 - (y - floor) / 3.0)));
            }
            return;
        }
        // fallen courses around the foot
        if (r <= 8 && kit.rand(x, 0, z, 5) < 0.35 - (r - 3.5) * 0.06) {
            int y = kit.ground(x, z) + 1;
            kit.set(x, y, z, kit.rand(x, 1, z, 9) < 0.5 ? kit.weathered("cobbled_gneiss", x, y, z, 0, 0.5) : RuinKit.block("gneiss_rocks"));
        }
    }

    // a round tarn with a ring of calcite stones and a paved landing to the west where the statue stands
    private void shrine(RuinKit kit, int x, int z, int ax, int az, int floor) {
        double r = Math.sqrt(ax * ax + az * az);
        if (r > 15) return;
        int top = kit.ground(x, z);
        for (int y = floor; y <= Math.max(top, floor + 8); y++) kit.clear(x, y, z);
        if (r <= 6.5) {
            int depth = r < 3 ? 4 : r < 5 ? 3 : 2;
            kit.footing(x, z, floor - 1, 6, "cobbled_gneiss");
            for (int y = floor - depth; y < floor; y++) kit.set(x, y, z, Blocks.WATER.getDefaultState());
            kit.set(x, floor - depth - 1, z, Blocks.GRAVEL.getDefaultState());
            return;
        }
        kit.footing(x, z, floor - 1, 8, "cobbled_gneiss");
        boolean landing = ax <= -7 && ax >= -11 && Math.abs(az) <= 2;
        if (landing) {
            if (isFind(ax, az)) kit.find(x, floor - 1, z, false, "tol_fuin");
            else kit.set(x, floor - 1, z, kit.weathered("calcite_tiles", x, floor - 1, z, 0.15, 0.1));
            return;
        }
        kit.set(x, floor - 1, z, r <= 7.5 ? kit.weathered("polished_calcite", x, floor - 1, z, 0, 0) : Blocks.GRASS_BLOCK.getDefaultState());
        // seven standing stones on the ring at radius 9, the landing's gap left open
        double angle = Math.atan2(az, ax);
        int slot = (int) Math.round((angle + Math.PI) / (2 * Math.PI) * 8) % 8;
        double sa = slot * 2 * Math.PI / 8 - Math.PI;
        int sx = (int) Math.round(9 * Math.cos(sa)), sz = (int) Math.round(9 * Math.sin(sa));
        if (ax == sx && az == sz && slot != 0) {
            int h = 3 + (int) (kit.rand(x, 0, z, 13) * 3);
            for (int y = floor; y < floor + h; y++) kit.set(x, y, z, kit.weathered("calcite_pillar", x, y, z, 0.2, 0.2));
            if (slot % 2 == 0) kit.set(x, floor + h, z, RuinKit.block("crystal_lamp").with(Properties.LIT, true));
        }
    }

    // a clearing under the pines: stake ring, two dead fires, bones and skulls where the fight was lost
    // pines grown up through the camp, in local coordinates
    private static final int[][] CAMP_PINES = {{-1, 3}, {5, 1}, {-6, -5}};
    private static final int[][] CAMP_TENTS = {{-4, -3}, {-4, 4}, {2, -5}};

    private void camp(RuinKit kit, int x, int z, int ax, int az, int floor) {
        campGround(kit, x, z, ax, az);
        pineCanopy(kit, x, z, ax, az);
    }

    private void campGround(RuinKit kit, int x, int z, int ax, int az) {
        double r = Math.sqrt(ax * ax + az * az);
        int y = kit.ground(x, z) + 1;
        if (r > 9.5) return;
        for (int c = y; c < y + 6; c++) if (!isPine(ax, az)) kit.clear(x, c, z);
        double roll = kit.rand(x, 0, z, 17);
        BlockState ground = roll < 0.3 ? Blocks.PODZOL.getDefaultState() : roll < 0.55 ? Blocks.MOSS_BLOCK.getDefaultState()
                : roll < 0.8 ? Blocks.COARSE_DIRT.getDefaultState() : Blocks.ROOTED_DIRT.getDefaultState();
        kit.set(x, y - 1, z, ground);
        // the ring wall, broken, with the gate gap to local east
        if (r >= 8.5) {
            if (ax > 0 && Math.abs(az) <= 1) return;
            int h = (int) Math.round(3 * kit.loopNoise(Math.atan2(az, ax) / (2 * Math.PI), 12, 19) - 0.4);
            for (int c = y; c < y + h; c++) kit.set(x, c, z, kit.weathered("cobbled_gneiss", x, c, z, 0, 0.6));
            if (h > 0 && kit.rand(x, 1, z, 21) < 0.4) kit.set(x, y + h, z, Blocks.MOSS_CARPET.getDefaultState());
            return;
        }
        if (isPine(ax, az)) {
            int h = 7 + (int) (kit.rand(x, 0, z, 23) * 4);
            for (int c = y; c < y + h; c++) kit.set(x, c, z, RuinKit.block("delduwath_pine_log"));
            return;
        }
        // tent platforms: mossy paving, corner posts, the odd fallen ridge pole and rotten canvas
        for (int[] t : CAMP_TENTS) {
            int tx = ax - t[0], tz = az - t[1];
            if (Math.abs(tx) <= 1 && Math.abs(tz) <= 1) {
                if (isFind(ax, az)) kit.find(x, y - 1, z, false, "tol_fuin");
                else kit.set(x, y - 1, z, kit.weathered("gneiss_tiles", x, y - 1, z, 0.3, 0.5));
                if (Math.abs(tx) + Math.abs(tz) == 1 && kit.rand(x, 7, z, 55) < 0.2) {
                    kit.heap(x, y, z, "tol_fuin");
                    return;
                }
                if (Math.abs(tx) == 1 && Math.abs(tz) == 1 && kit.rand(x, 3, z, 27) < 0.75) {
                    int h = 1 + (int) (kit.rand(x, 4, z, 29) * 2);
                    for (int c = y; c < y + h; c++) kit.set(x, c, z, RuinKit.block("delduwath_pine_fence"));
                } else if (tz == 0 && kit.rand(t[0], 5, t[1], 31) < 0.5) {
                    kit.set(x, y, z, RuinKit.block("stripped_delduwath_pine_log").with(Properties.AXIS, Direction.Axis.X));
                } else if (kit.rand(x, 6, z, 33) < 0.3) {
                    kit.set(x, y, z, Blocks.LIGHT_GRAY_CARPET.getDefaultState());
                }
                return;
            }
        }
        // the hearth: a ring of stones round a dead fire
        if (Math.abs(ax) <= 1 && Math.abs(az) <= 1) {
            kit.set(x, y - 1, z, RuinKit.block("cobbled_gneiss"));
            if (ax == 0 && az == 0) kit.set(x, y, z, Blocks.CAMPFIRE.getDefaultState().with(Properties.LIT, false));
            else if (kit.rand(x, 7, z, 35) < 0.6) kit.set(x, y, z, RuinKit.block("cobbled_gneiss_slab"));
            return;
        }
        double scatter = kit.rand(x, 8, z, 37);
        if (scatter < 0.035) kit.set(x, y, z, Blocks.SKELETON_SKULL.getDefaultState().with(Properties.ROTATION, (int) (kit.rand(x, 9, z, 39) * 16)));
        else if (scatter < 0.07) kit.set(x, y, z, Blocks.BONE_BLOCK.getDefaultState().with(Properties.AXIS, kit.rand(x, 10, z, 41) < 0.5 ? Direction.Axis.X : Direction.Axis.Z));
        else if (scatter < 0.18) kit.set(x, y, z, Blocks.FERN.getDefaultState());
        else if (scatter < 0.26) kit.set(x, y, z, Blocks.MOSS_CARPET.getDefaultState());
    }

    private static boolean isPine(int ax, int az) {
        for (int[] p : CAMP_PINES) if (p[0] == ax && p[1] == az) return true;
        return false;
    }

    // a narrow cone of pine needles round the top of each trunk
    private void pineCanopy(RuinKit kit, int x, int z, int ax, int az) {
        for (int[] p : CAMP_PINES) {
            int dx = ax - p[0], dz = az - p[1];
            if (dx == 0 && dz == 0) continue;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > 3) continue;
            int h = 7 + (int) (kit.rand(at(p[0], p[1]).getX(), 0, at(p[0], p[1]).getZ(), 23) * 4);
            int base = kit.ground(at(p[0], p[1]).getX(), at(p[0], p[1]).getZ()) + 1;
            for (int c = base + h - 5; c <= base + h; c++) {
                double reach = 3.0 - (c - (base + h - 5)) * 0.5;
                if (d <= reach && kit.rand(x, c, z, 43) < 0.85) kit.set(x, c, z, RuinKit.block("delduwath_pine_leaves").with(Properties.PERSISTENT, true));
            }
        }
    }

    // a hall of the Mirdain: limestone footings, wall stubs, a pillared porch to local east, a cold hearth, holly over it all
    private void eregion(RuinKit kit, int x, int z, int ax, int az, int floor) {
        boolean inside = Math.abs(ax) <= 7 && Math.abs(az) <= 5;
        boolean porch = ax > 7 && ax <= 11 && Math.abs(az) <= 5;
        if (!inside && !porch) {
            double r = Math.max(Math.abs(ax) - 7, Math.abs(az) - 5);
            if (r <= 4 && kit.rand(x, 0, z, 71) < 0.18 - r * 0.03) {
                int y = kit.ground(x, z) + 1;
                kit.set(x, y, z, kit.rand(x, 1, z, 73) < 0.5 ? RuinKit.block("limestone_rocks") : kit.weathered("cobbled_limestone", x, y, z, 0, 0.4));
            }
            return;
        }
        kit.footing(x, z, floor - 1, 8, "cobbled_limestone");
        for (int y = floor; y < floor + 10; y++) kit.clear(x, y, z);
        if (porch) {
            kit.set(x, floor - 1, z, kit.weathered("limestone_tiles", x, floor - 1, z, 0.35, 0.2));
            if (ax == 10 && Math.abs(az) % 3 == 1) {
                int h = 2 + (int) (kit.rand(x, 0, z, 75) * 5);
                for (int y = floor; y < floor + h; y++) kit.set(x, y, z, kit.weathered("limestone_pillar", x, y, z, 0.35, 0.2));
            }
            return;
        }
        boolean wall = Math.abs(ax) == 7 || Math.abs(az) == 5;
        double r = kit.rand(x, 0, z, 77);
        if (!wall) {
            if (isFind(ax, az)) kit.find(x, floor - 1, z, false, "eregion");
            else kit.set(x, floor - 1, z, r < 0.25 ? Blocks.COARSE_DIRT.getDefaultState() : kit.weathered("limestone_tiles", x, floor - 1, z, 0.35, 0.2));
            if (ax == -5 && az == -2) kit.set(x, floor, z, Blocks.CAMPFIRE.getDefaultState().with(Properties.LIT, false));
            else if (!isFind(ax, az) && kit.rand(x, 2, z, 81) < 0.05) kit.heap(x, floor, z, "eregion");
            else if (kit.rand(x, 1, z, 79) < 0.05) kit.set(x, floor, z, RuinKit.block("holly_leaves").with(Properties.PERSISTENT, true));
            return;
        }
        if (ax == 7 && Math.abs(az) <= 1) return; // doorway to the porch
        kit.set(x, floor - 1, z, kit.weathered("limestone_bricks", x, floor - 1, z, 0.3, 0.2));
        int h = (int) Math.round(1 + 5 * kit.loopNoise((ax * 0.31 + az * 0.57) / 8.0, 8, 81));
        for (int y = floor; y < floor + h; y++) {
            boolean window = (y == floor + 2 || y == floor + 3) && Math.abs(az) == 5 && Math.floorMod(ax, 4) == 1;
            kit.set(x, y, z, window ? RuinKit.block("limestone_carved_window") : kit.weathered("limestone_bricks", x, y, z, 0.35, 0.25));
        }
        if (kit.rand(x, 2, z, 83) < 0.25) kit.set(x, floor + h, z, RuinKit.block("holly_leaves").with(Properties.PERSISTENT, true));
    }

    // the Stone of the Hapless on Tol Morwen: Túrin's tall grave stone, Morwen's lower one beside it, a worn ring of
    // flags around them and seregon and niphredil in the grass; no loot, nothing guards it
    private void hapless(RuinKit kit, int x, int z, int ax, int az, int floor) {
        double r = Math.sqrt(ax * ax + az * az);
        if (r > 8) return;
        for (int y = floor; y < floor + 8; y++) kit.clear(x, y, z);
        boolean ring = r >= 4.5 && r < 5.5;
        if (r < 3.5 || ring) kit.set(x, floor - 1, z, kit.weathered("gneiss_tiles", x, floor - 1, z, 0.3, ring ? 0.4 : 0.15));
        else kit.set(x, floor - 1, z, Blocks.GRASS_BLOCK.getDefaultState());
        boolean turin = ax == 0 && (az == -1 || az == 0);
        boolean morwen = ax == 0 && az == 3;
        if (turin || morwen) {
            int h = turin ? 5 : 3;
            kit.footing(x, z, floor - 1, 4, "cobbled_gneiss");
            for (int y = floor; y < floor + h; y++) kit.set(x, y, z, y == floor ? RuinKit.block("polished_gneiss") : RuinKit.block("smooth_gneiss"));
            return;
        }
        if (r >= 3.5 && !ring && kit.rand(x, 5, z, 91) < 0.28) {
            kit.set(x, floor, z, RuinKit.block(kit.rand(x, 6, z, 93) < 0.6 ? "seregon" : "niphredil"));
        }
    }

    // a wall sign facing local west on the stone east of it
    private void inscribe(RuinKit kit, BlockPos at, int y, String... lines) {
        if (!kit.inChunk(at.getX(), y, at.getZ())) return;
        BlockPos pos = new BlockPos(at.getX(), y, at.getZ());
        kit.set(pos.getX(), y, pos.getZ(), Blocks.SPRUCE_WALL_SIGN.getDefaultState().with(Properties.HORIZONTAL_FACING, face(Direction.WEST)));
        if (kit.world().getBlockEntity(pos) instanceof SignBlockEntity sign) {
            // loaded as saved data, the way a structure template fills its signs: setText would notify a world the
            // half-generated chunk's sign does not have yet
            SignText text = sign.getFrontText();
            for (int i = 0; i < 4; i++) text = text.withMessage(i, Text.literal(lines[i]));
            var ops = kit.world().getRegistryManager().getOps(NbtOps.INSTANCE);
            NbtCompound data = new NbtCompound();
            data.put("front_text", SignText.CODEC.encodeStart(ops, text.withGlowing(false)).getOrThrow());
            data.putBoolean("is_waxed", true);
            sign.read(NbtReadView.create(ErrorReporter.EMPTY, kit.world().getRegistryManager(), data));
        }
    }

    // a drowned colonnade on the sea floor: a pavement, two rows of snapped columns, sand drifts with finds in them
    private void sunken(RuinKit kit, int x, int z, int ax, int az, int floor) {
        if (Math.abs(ax) > 11 || Math.abs(az) > 7) return;
        int y = kit.ground(x, z);
        double roll = kit.rand(x, 0, z, 37);
        boolean dais = ax >= 6 && ax <= 9 && Math.abs(az) <= 3;
        double drift = kit.rand(x, 5, z, 37);
        if (isFind(ax, az) && drift < 0.33) kit.find(x, y, z, net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.BURIED_SILT, "sunken_ruin");
        else if (isFind(ax, az)) kit.find(x, y, z, drift < 0.66, "sunken_ruin");
        else if (roll < 0.6) kit.set(x, y, z, kit.weathered("calcite_tiles", x, y, z, 0.35, 0.25));
        else kit.set(x, y, z, Blocks.SAND.getDefaultState());
        if (dais) {
            kit.set(x, y + 1, z, kit.weathered("calcite_bricks", x, y + 1, z, 0.35, 0.3));
            return;
        }
        if (ax == 5 && Math.abs(az) <= 3) {   // steps up onto the dais
            kit.set(x, y + 1, z, RuinKit.block("calcite_brick_stairs").with(Properties.HORIZONTAL_FACING, face(Direction.EAST)).with(Properties.WATERLOGGED, true));
            return;
        }
        boolean colonnade = Math.abs(az) == 6 && Math.floorMod(ax, 3) == 0;
        boolean arch = ax == -2 && Math.abs(az) == 2;
        if (colonnade || arch) {
            int h = arch ? 5 : 1 + (int) (kit.rand(x, 1, z, 41) * 6);
            for (int c = y + 1; c <= y + h; c++) kit.set(x, c, z, kit.weathered("calcite_pillar", x, c, z, 0.4, 0.35));
            return;
        }
        if (ax == -2 && Math.abs(az) < 2 && kit.rand(center.getX(), 2, center.getZ(), 45) < 0.7) {   // the lintel, sometimes fallen
            kit.set(x, y + 6, z, kit.weathered("calcite_bricks", x, y + 6, z, 0.4, 0.3));
            return;
        }
        if (!water(kit, x, y + 1, z)) return;
        if (!isFind(ax, az) && kit.rand(x, 6, z, 57) < 0.04) {
            kit.heap(x, y + 1, z, "sunken_ruin");
            return;
        }
        double weed = kit.rand(x, 3, z, 47);
        if (weed < 0.05 && Math.abs(az) >= 5) {
            int h = 2 + (int) (kit.rand(x, 4, z, 49) * 5);
            int c = y + 1;
            for (; c < y + h && water(kit, x, c + 1, z); c++) kit.set(x, c, z, Blocks.KELP_PLANT.getDefaultState());
            kit.set(x, c, z, Blocks.KELP.getDefaultState());
        } else if (weed < 0.25) {
            kit.set(x, y + 1, z, Blocks.SEAGRASS.getDefaultState());
        }
    }

    private static boolean water(RuinKit kit, int x, int y, int z) {
        return kit.inChunk(x, y, z) && kit.world().getBlockState(new BlockPos(x, y, z)).isOf(Blocks.WATER);
    }

}

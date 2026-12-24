package net.sevenstars.middleearth.features.generation.caves;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.Chunk;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.special.SkeletonBlock;
import net.sevenstars.middleearth.block.special.remains.ArmedRemains;
import net.sevenstars.middleearth.block.special.torches.MEWallTorchBlock;
import net.sevenstars.middleearth.features.generation.biomes.caves.DeepThemes;
import net.sevenstars.middleearth.features.generation.biomes.caves.DepthBands;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// The labyrinths of the deeps, carved into the cave sampler as air and dressed afterwards.
//  orc tunnels   hewn, 3 wide and 3-4 tall, a maze on a 12-block grid in 96-block cells at the medgon level
//                (-60..-40), loops and dead ends, steps where node heights differ, timber props; densest toward
//                Gundabad. Neighbouring cells' mazes join at their borders
//  lurker bores  below -150 in the gnawed deeps: round tubes pinching from 8 blocks to 2, between junction chambers
//                one per 64-block cell, joined to their neighbours in a tangle
// Some junctions hold a dead camp, and so does the ledge path of one lake in four: dwarves lean toward Moria, orcs
// toward Gundabad.
// Everything a chunk needs is rasterised once into per-column air runs over the chunk and a small margin.
public final class Labyrinths {
    private static final int ORC_CELL = 96;
    private static final int ORC_NODES = 8;
    private static final int ORC_SPACING = 12;
    private static final int ORC_OFFSET = 6;
    private static final int ORC_LEVEL = -56;
    private static final int ORC_LEVEL_SPAN = 10;
    private static final int ORC_STEP = 3;
    private static final int ORC_MIN_FLOOR = -90; // the deep floor under a node must lie below this
    private static final float ORC_LOOPS = 0.15f;
    private static final int PROP_SPACING = 6;

    private static final int LURK_CELL = 64;
    private static final int LURK_TOP = -150;
    private static final int LURK_BOTTOM = -235;
    private static final int LURK_FLOOR_GAP = 6;

    private static final int CAMP_ONE_IN = 3; // junctions
    private static final int LAKE_CAMP_ONE_IN = 4; // lakes
    private static final float LEDGE_SHARE = 0.95f; // of the outline, out on the ledge path
    private static final int CAMP_FLOOR_REACH = 6;
    private static final int[] GUNDABAD = {50550, 20010};
    private static final int[] MORIA = {48600, 36300};
    private static final double GUNDABAD_REACH = 4000;

    private static final Direction[] FACINGS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final int MARGIN = 2;
    private static final int SPAN = 16 + 2 * MARGIN;
    private static final int MAX_RUNS = 6;

    private static final Identifier DWARF_HOARD = MiddleEarth.id("structures/deep_camp/dwarf_hoard");
    private static final Identifier ORC_HOARD = MiddleEarth.id("structures/deep_camp/orc_hoard");
    private static final Identifier DWARF_SUPPLIES = MiddleEarth.id("structures/longbeards/provisions");
    private static final Identifier DWARF_TOOLS = MiddleEarth.id("structures/longbeards/mining");
    private static final Identifier ORC_SUPPLIES = MiddleEarth.id("structures/gundabad/storage");
    private static final Identifier ORC_FOOD = MiddleEarth.id("structures/gundabad/food");

    private Labyrinths() {
    }

    public static Near near(long seed, MiddleEarthMapRuntime map, int startX, int startZ) {
        return near(seed, map, startX, startZ, new MistyCaves(seed).lakesNear(map, startX, startZ));
    }

    // with the lakes around the chunk already found
    public static Near near(long seed, MiddleEarthMapRuntime map, int startX, int startZ, Lake[] lakes) {
        Near near = new Near(seed, map, startX, startZ);
        near.orcs();
        near.lurkers();
        near.lakeCamps(lakes);
        return near.empty() ? null : near;
    }

    private record CampKey(long seed, int chunkX, int chunkZ) {}

    private static final int[][] NO_CAMPS = new int[0][];
    // guarded by its own lock: spawning asks from the server thread, generation from workers
    private static final Map<CampKey, int[][]> CAMP_CACHE = new java.util.LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CampKey, int[][]> eldest) {
            return size() > 1024;
        }
    };

    // camps whose room touches this chunk, each as x, floor, z and 1 for dwarves / 0 for orcs
    public static int[][] campsInChunk(long seed, MiddleEarthMapRuntime map, int chunkX, int chunkZ) {
        CampKey key = new CampKey(seed, chunkX, chunkZ);
        synchronized (CAMP_CACHE) {
            int[][] known = CAMP_CACHE.get(key);
            if (known != null) return known;
        }
        Near near = near(seed, map, chunkX << 4, chunkZ << 4);
        int[][] found = NO_CAMPS;
        if (near != null && !near.camps.isEmpty()) {
            found = new int[near.camps.size()][];
            for (int i = 0; i < found.length; i++) {
                Camp camp = near.camps.get(i);
                found[i] = new int[]{camp.x, camp.floor, camp.z, camp.dwarf ? 1 : 0};
            }
        }
        synchronized (CAMP_CACHE) {
            CAMP_CACHE.put(key, found);
        }
        return found;
    }

    // the nearest camp within reach blocks across and 16 up or down, as campsInChunk gives it, or null
    public static int[] campNear(long seed, MiddleEarthMapRuntime map, int x, int y, int z, int reach) {
        int[] best = null;
        long bestDistance = (long) reach * reach;
        for (int cx = (x - reach) >> 4; cx <= (x + reach) >> 4; cx++) {
            for (int cz = (z - reach) >> 4; cz <= (z + reach) >> 4; cz++) {
                for (int[] camp : campsInChunk(seed, map, cx, cz)) {
                    long d = (long) (camp[0] - x) * (camp[0] - x) + (long) (camp[2] - z) * (camp[2] - z);
                    if (d <= bestDistance && Math.abs(camp[1] - y) <= 16) {
                        bestDistance = d;
                        best = camp;
                    }
                }
            }
        }
        return best;
    }

    private record Segment(int ax, int az, int bx, int bz, int fa, int fb, int height) {}

    private record Camp(int x, int z, int floor, int half, boolean dwarf, boolean round) {}

    public static final class Near {
        private final long seed;
        private final MiddleEarthMapRuntime map;
        private final int startX, startZ, x0, z0;
        private final int[] runs = new int[SPAN * SPAN * MAX_RUNS * 2];
        private final byte[] counts = new byte[SPAN * SPAN];
        private final List<Segment> segments = new ArrayList<>();
        private final List<Camp> camps = new ArrayList<>();
        private final Map<Long, int[]> lurkNodes = new HashMap<>();
        private int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;

        private Near(long seed, MiddleEarthMapRuntime map, int startX, int startZ) {
            this.seed = seed;
            this.map = map;
            this.startX = startX;
            this.startZ = startZ;
            this.x0 = startX - MARGIN;
            this.z0 = startZ - MARGIN;
        }

        private boolean empty() {
            return minY > maxY && camps.isEmpty();
        }

        // a camp on the ledge path of one lake in LAKE_CAMP_ONE_IN, off to one side of the tunnel mouth at its middle
        private void lakeCamps(Lake[] lakes) {
            MistyCaves caves = new MistyCaves(seed);
            for (Lake lake : lakes) {
                long h = hash(seed, lake.x, lake.z, 0x1AC);
                if (Math.floorMod(h, LAKE_CAMP_ONE_IN) != 0) continue;
                float angle = lake.ledgeAngle + ((h >>> 8 & 1) == 0 ? 1 : -1) * 0.07f * MathHelper.TAU;
                float dx = MathHelper.cos(angle), dz = MathHelper.sin(angle);
                // the outline where the camp stands, found by stepping onto it twice
                float wobble = caves.outline(lake.wobble, lake.x + dx * lake.rx, lake.z + dz * lake.rz);
                for (int i = 0; i < 2; i++) {
                    wobble = caves.outline(lake.wobble, lake.x + dx * lake.rx * wobble * LEDGE_SHARE, lake.z + dz * lake.rz * wobble * LEDGE_SHARE);
                }
                int x = Math.round(lake.x + dx * lake.rx * wobble * LEDGE_SHARE);
                int z = Math.round(lake.z + dz * lake.rz * wobble * LEDGE_SHARE);
                int half = 2;
                if (touches(x - half, x + half, z - half, z + half)) camps.add(new Camp(x, z, lake.waterTop, half, dwarf(x, z, h), true));
            }
        }

        public boolean carves(int x, int y, int z) {
            if (y < minY || y > maxY) return false;
            int cx = x - x0, cz = z - z0;
            if (cx < 0 || cz < 0 || cx >= SPAN || cz >= SPAN) return false;
            int column = cx * SPAN + cz;
            int base = column * MAX_RUNS * 2;
            for (int i = 0; i < counts[column]; i++) {
                if (y >= runs[base + i * 2] && y <= runs[base + i * 2 + 1]) return true;
            }
            return false;
        }

        // air from lo to hi in one column, merged with the runs already there
        private void air(int x, int z, int lo, int hi) {
            int cx = x - x0, cz = z - z0;
            if (cx < 0 || cz < 0 || cx >= SPAN || cz >= SPAN || hi < lo) return;
            int column = cx * SPAN + cz;
            int base = column * MAX_RUNS * 2;
            int n = counts[column];
            for (int i = 0; i < n; i++) {
                int a = runs[base + i * 2], b = runs[base + i * 2 + 1];
                if (lo <= b + 1 && hi >= a - 1) {
                    lo = Math.min(lo, a);
                    hi = Math.max(hi, b);
                    runs[base + i * 2] = runs[base + (n - 1) * 2];
                    runs[base + i * 2 + 1] = runs[base + (n - 1) * 2 + 1];
                    n--;
                    i = -1;
                }
            }
            if (n == MAX_RUNS) {
                runs[base + (n - 1) * 2] = Math.min(lo, runs[base + (n - 1) * 2]);
                runs[base + (n - 1) * 2 + 1] = Math.max(hi, runs[base + (n - 1) * 2 + 1]);
            } else {
                runs[base + n * 2] = lo;
                runs[base + n * 2 + 1] = hi;
                n++;
            }
            counts[column] = (byte) n;
            minY = Math.min(minY, lo);
            maxY = Math.max(maxY, hi);
        }

        private void box(int xa, int xb, int za, int zb, int lo, int hi) {
            for (int x = Math.max(xa, x0); x <= Math.min(xb, x0 + SPAN - 1); x++) {
                for (int z = Math.max(za, z0); z <= Math.min(zb, z0 + SPAN - 1); z++) air(x, z, lo, hi);
            }
        }

        private void ellipsoid(double cx, double cy, double cz, double r, double ry) {
            for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) {
                if (x < x0 || x >= x0 + SPAN) continue;
                for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) {
                    if (z < z0 || z >= z0 + SPAN) continue;
                    double dx = x + 0.5 - cx, dz = z + 0.5 - cz;
                    double d = 1 - (dx * dx + dz * dz) / (r * r);
                    if (d <= 0) continue;
                    double h = ry * Math.sqrt(d);
                    air(x, z, (int) Math.round(cy - h), (int) Math.round(cy + h));
                }
            }
        }

        private boolean touches(int xa, int xb, int za, int zb) {
            return xb >= x0 && xa < x0 + SPAN && zb >= z0 && za < z0 + SPAN;
        }

        // orc tunnels

        private void orcs() {
            int first = Math.floorDiv(x0 - ORC_OFFSET - 8, ORC_CELL) - 1, last = Math.floorDiv(x0 + SPAN + 8, ORC_CELL);
            int firstZ = Math.floorDiv(z0 - ORC_OFFSET - 8, ORC_CELL) - 1, lastZ = Math.floorDiv(z0 + SPAN + 8, ORC_CELL);
            for (int mx = first; mx <= last; mx++) {
                for (int mz = firstZ; mz <= lastZ; mz++) {
                    if (!touches(mx * ORC_CELL - 8, (mx + 1) * ORC_CELL + ORC_OFFSET + 8, mz * ORC_CELL - 8, (mz + 1) * ORC_CELL + ORC_OFFSET + 8)) continue;
                    if (orcLevel(mx, mz) == Integer.MIN_VALUE) continue;
                    orcMaze(mx, mz);
                }
            }
        }

        // the cell's base floor, or MIN_VALUE where it has no maze
        private int orcLevel(int mx, int mz) {
            long h = hash(seed, mx, mz, 0x0C1);
            int cx = mx * ORC_CELL + ORC_CELL / 2, cz = mz * ORC_CELL + ORC_CELL / 2;
            double d = Math.hypot(cx - GUNDABAD[0], cz - GUNDABAD[1]);
            double density = 0.3 + 0.6 * Math.max(0, 1 - d / GUNDABAD_REACH);
            if ((h & 0xFFFF) / 65536.0 >= density) return Integer.MIN_VALUE;
            if (DepthBands.deepFloor(map, cx, cz, seed) >= ORC_MIN_FLOOR) return Integer.MIN_VALUE;
            return ORC_LEVEL + (int) ((h >>> 16) % ORC_LEVEL_SPAN);
        }

        private int nodeX(int mx, int i) {
            return mx * ORC_CELL + ORC_OFFSET + i * ORC_SPACING;
        }

        private boolean nodeActive(int x, int z) {
            return DepthBands.deepFloor(map, x, z, seed) < ORC_MIN_FLOOR;
        }

        private int nodeFloor(int level, int x, int z) {
            return level + (int) Math.floorMod(hash(seed, x, z, 0x0C2), 2 * ORC_STEP + 1) - ORC_STEP;
        }

        private void orcMaze(int mx, int mz) {
            int level = orcLevel(mx, mz);
            boolean[] active = new boolean[ORC_NODES * ORC_NODES];
            int[] floors = new int[ORC_NODES * ORC_NODES];
            int start = -1;
            for (int i = 0; i < ORC_NODES; i++) {
                for (int j = 0; j < ORC_NODES; j++) {
                    int x = nodeX(mx, i), z = nodeX(mz, j);
                    active[i * ORC_NODES + j] = nodeActive(x, z);
                    floors[i * ORC_NODES + j] = nodeFloor(level, x, z);
                    if (active[i * ORC_NODES + j] && start < 0) start = i * ORC_NODES + j;
                }
            }
            if (start < 0) return;
            // edges: bit 0 toward +x, bit 1 toward +z
            int[] edges = new int[ORC_NODES * ORC_NODES];
            java.util.Random random = new java.util.Random(hash(seed, mx, mz, 0x0C3));
            boolean[] seen = new boolean[ORC_NODES * ORC_NODES];
            int[] stack = new int[ORC_NODES * ORC_NODES];
            int top = 0;
            stack[top++] = start;
            seen[start] = true;
            int[] dirs = {0, 1, 2, 3};
            while (top > 0) {
                int node = stack[top - 1];
                int i = node / ORC_NODES, j = node % ORC_NODES;
                for (int k = 3; k > 0; k--) {
                    int r = random.nextInt(k + 1);
                    int t = dirs[k]; dirs[k] = dirs[r]; dirs[r] = t;
                }
                boolean moved = false;
                for (int dir : dirs) {
                    int ni = i + (dir == 0 ? 1 : dir == 1 ? -1 : 0), nj = j + (dir == 2 ? 1 : dir == 3 ? -1 : 0);
                    if (ni < 0 || nj < 0 || ni >= ORC_NODES || nj >= ORC_NODES) continue;
                    int next = ni * ORC_NODES + nj;
                    if (seen[next] || !active[next]) continue;
                    link(edges, i, j, ni, nj);
                    seen[next] = true;
                    stack[top++] = next;
                    moved = true;
                    break;
                }
                if (!moved) top--;
            }
            for (int i = 0; i < ORC_NODES; i++) {
                for (int j = 0; j < ORC_NODES; j++) {
                    int node = i * ORC_NODES + j;
                    if (!seen[node]) continue;
                    if (i + 1 < ORC_NODES && seen[node + ORC_NODES] && random.nextFloat() < ORC_LOOPS) edges[node] |= 1;
                    if (j + 1 < ORC_NODES && seen[node + 1] && random.nextFloat() < ORC_LOOPS) edges[node] |= 2;
                }
            }
            int[] degree = new int[ORC_NODES * ORC_NODES];
            for (int i = 0; i < ORC_NODES; i++) {
                for (int j = 0; j < ORC_NODES; j++) {
                    int node = i * ORC_NODES + j;
                    if ((edges[node] & 1) != 0) { degree[node]++; degree[node + ORC_NODES]++; }
                    if ((edges[node] & 2) != 0) { degree[node]++; degree[node + 1]++; }
                }
            }
            for (int i = 0; i < ORC_NODES; i++) {
                for (int j = 0; j < ORC_NODES; j++) {
                    int node = i * ORC_NODES + j;
                    if (!seen[node]) continue;
                    int x = nodeX(mx, i), z = nodeX(mz, j), f = floors[node];
                    if ((edges[node] & 1) != 0) corridor(x, z, nodeX(mx, i + 1), z, f, floors[node + ORC_NODES]);
                    if ((edges[node] & 2) != 0) corridor(x, z, x, nodeX(mz, j + 1), f, floors[node + 1]);
                    long h = hash(seed, x, z, 0x0C4);
                    if (degree[node] >= 3 && Math.floorMod(h, CAMP_ONE_IN) == 0) {
                        int half = 4;
                        box(x - half, x + half, z - half, z + half, f + 1, f + 5);
                        if (touches(x - half, x + half, z - half, z + half)) camps.add(new Camp(x, z, f, half, dwarf(x, z, h), false));
                    } else if (Math.floorMod(h >>> 8, 10) == 0) {
                        box(x - 3, x + 3, z - 3, z + 3, f + 1, f + 5);
                    } else {
                        box(x - 1, x + 1, z - 1, z + 1, f + 1, f + 4);
                    }
                }
            }
            // joins to the next cells, where both ends are part of their mazes' nodes
            for (int axis = 0; axis < 2; axis++) {
                int nmx = mx + (axis == 0 ? 1 : 0), nmz = mz + (axis == 1 ? 1 : 0);
                int otherLevel = orcLevel(nmx, nmz);
                if (otherLevel == Integer.MIN_VALUE) continue;
                long h = hash(seed, mx * 2 + axis, mz, 0x0C5);
                int joins = (h & 3) == 0 ? 2 : 1;
                for (int k = 0; k < joins; k++) {
                    int row = (int) Math.floorMod(h >>> (8 + k * 8), ORC_NODES);
                    int ax = axis == 0 ? nodeX(mx, ORC_NODES - 1) : nodeX(mx, row);
                    int az = axis == 0 ? nodeX(mz, row) : nodeX(mz, ORC_NODES - 1);
                    int bx = axis == 0 ? nodeX(nmx, 0) : ax;
                    int bz = axis == 0 ? az : nodeX(nmz, 0);
                    int an = axis == 0 ? (ORC_NODES - 1) * ORC_NODES + row : row * ORC_NODES + ORC_NODES - 1;
                    if (!seen[an] || !nodeActive(bx, bz)) continue;
                    corridor(ax, az, bx, bz, floors[an], nodeFloor(otherLevel, bx, bz));
                }
            }
        }

        private static void link(int[] edges, int i, int j, int ni, int nj) {
            if (ni == i + 1) edges[i * ORC_NODES + j] |= 1;
            else if (ni == i - 1) edges[ni * ORC_NODES + nj] |= 1;
            else if (nj == j + 1) edges[i * ORC_NODES + j] |= 2;
            else edges[ni * ORC_NODES + nj] |= 2;
        }

        private void corridor(int ax, int az, int bx, int bz, int fa, int fb) {
            int height = 3 + (int) Math.floorMod(hash(seed, ax + bx, az + bz, 0x0C6), 2);
            boolean alongX = az == bz;
            int length = alongX ? Math.abs(bx - ax) : Math.abs(bz - az);
            if (!touches(Math.min(ax, bx) - 2, Math.max(ax, bx) + 2, Math.min(az, bz) - 2, Math.max(az, bz) + 2)) return;
            segments.add(new Segment(ax, az, bx, bz, fa, fb, height));
            int step = alongX ? Integer.signum(bx - ax) : Integer.signum(bz - az);
            for (int t = 0; t <= length; t++) {
                int x = alongX ? ax + t * step : ax, z = alongX ? az : az + t * step;
                int f = Math.round(fa + (fb - fa) * (float) t / length);
                for (int w = -1; w <= 1; w++) {
                    int cx = alongX ? x : x + w, cz = alongX ? z + w : z;
                    int rough = Math.floorMod(hash(seed, cx, cz, 0x0C7), 7) == 0 ? 1 : 0;
                    air(cx, cz, f + 1, f + height + rough);
                }
            }
        }

        private boolean dwarf(int x, int z, long h) {
            double toGundabad = Math.hypot(x - GUNDABAD[0], z - GUNDABAD[1]);
            double toMoria = Math.hypot(x - MORIA[0], z - MORIA[1]);
            return (h >>> 20 & 0xFFFF) / 65536.0 < toGundabad / (toGundabad + toMoria);
        }

        // lurker bores

        // x, y, z, chamber radius of the cell's junction, or null where it has none
        private int[] lurkNode(int cx, int cz) {
            return lurkNodes.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), key -> {
                java.util.Random random = new java.util.Random(hash(seed, cx, cz, 0x1A1));
                int x = cx * LURK_CELL + 12 + random.nextInt(LURK_CELL - 24);
                int z = cz * LURK_CELL + 12 + random.nextInt(LURK_CELL - 24);
                int radius = 5 + random.nextInt(5);
                int y = LURK_BOTTOM + random.nextInt(LURK_TOP - LURK_BOTTOM);
                if (DeepThemes.at(x, z, seed) != DeepThemes.Theme.GNAWED) return null;
                int floor = DepthBands.deepFloor(map, x, z, seed);
                y = Math.max(y, floor + LURK_FLOOR_GAP + radius);
                if (y > LURK_TOP) return null;
                return new int[]{x, y, z, radius};
            });
        }

        private void lurkers() {
            int first = Math.floorDiv(x0, LURK_CELL) - 2, last = Math.floorDiv(x0 + SPAN, LURK_CELL) + 1;
            int firstZ = Math.floorDiv(z0, LURK_CELL) - 2, lastZ = Math.floorDiv(z0 + SPAN, LURK_CELL) + 1;
            for (int cx = first; cx <= last; cx++) {
                for (int cz = firstZ; cz <= lastZ; cz++) {
                    int[] a = lurkNode(cx, cz);
                    if (a == null) continue;
                    long h = hash(seed, cx, cz, 0x1A2);
                    double ry = Math.max(3, a[3] * 0.6);
                    if (touches(a[0] - a[3], a[0] + a[3], a[2] - a[3], a[2] + a[3])) {
                        ellipsoid(a[0], a[1], a[2], a[3], ry);
                        if (Math.floorMod(h, 6) == 0) camps.add(new Camp(a[0], a[2], (int) Math.round(a[1] - ry), a[3] - 2, dwarf(a[0], a[2], h), true));
                    }
                    if ((h >>> 8 & 0xFF) < 205) bore(a, lurkNode(cx + 1, cz), h >>> 16);
                    if ((h >>> 24 & 0xFF) < 205) bore(a, lurkNode(cx, cz + 1), h >>> 32);
                    if ((h >>> 40 & 0xFF) < 77) bore(a, lurkNode(cx + 1, cz + 1), h >>> 48);
                }
            }
        }

        private void bore(int[] a, int[] b, long h) {
            if (b == null) return;
            int reach = 12;
            if (!touches(Math.min(a[0], b[0]) - reach, Math.max(a[0], b[0]) + reach, Math.min(a[2], b[2]) - reach, Math.max(a[2], b[2]) + reach)) return;
            double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
            double length = Math.sqrt(dx * dx + dz * dz);
            double px = -dz / length, pz = dx / length;
            java.util.Random random = new java.util.Random(h ^ seed);
            double bend = (random.nextDouble() - 0.5) * 0.5 * length;
            double rise = (random.nextDouble() - 0.5) * 16;
            double f1 = 2 + random.nextDouble() * 3, f2 = 5 + random.nextDouble() * 4;
            double p1 = random.nextDouble() * 6.28, p2 = random.nextDouble() * 6.28;
            int steps = (int) Math.ceil(length);
            for (int s = 0; s <= steps; s++) {
                double t = (double) s / steps;
                double arc = Math.sin(Math.PI * t);
                double wiggle = 2.5 * Math.sin(t * f2 * Math.PI + p2);
                double x = a[0] + dx * t + px * (bend * arc + wiggle);
                double z = a[2] + dz * t + pz * (bend * arc + wiggle);
                double y = a[1] + dy * t + rise * arc + 1.5 * Math.sin(t * f1 * Math.PI + p1);
                double shape = 0.5 + 0.5 * (0.6 * Math.sin(t * f1 * Math.PI * 2 + p2) + 0.4 * Math.sin(t * f2 * Math.PI + p1));
                double r = 1 + 3 * shape;
                if (x + r < x0 || x - r > x0 + SPAN || z + r < z0 || z - r > z0 + SPAN) continue;
                int floor = DepthBands.deepFloor(map, (int) x, (int) z, seed);
                if (floor >= DepthBands.SHALLOW_FLOOR) continue;
                y = Math.max(y, floor + 3 + r);
                ellipsoid(x, y, z, r, r);
            }
        }

        // dressing

        public void dress(Chunk chunk, BlockBuffer blocks) {
            BlockPos.Mutable pos = new BlockPos.Mutable();
            for (Segment s : segments) props(blocks, s);
            for (Camp camp : camps) camp(chunk, blocks, camp, pos);
        }

        private boolean inChunk(int x, int z) {
            return x >= startX && x < startX + 16 && z >= startZ && z < startZ + 16;
        }

        private static boolean solid(BlockState state) {
            return !state.isAir() && state.getFluidState().isEmpty() && state.isOpaque();
        }

        // posts against both walls, with a beam across where the tunnel is tall enough
        private void props(BlockBuffer blocks, Segment s) {
            boolean alongX = s.az == s.bz;
            int length = alongX ? Math.abs(s.bx - s.ax) : Math.abs(s.bz - s.az);
            int step = alongX ? Integer.signum(s.bx - s.ax) : Integer.signum(s.bz - s.az);
            BlockState post = Blocks.DARK_OAK_LOG.getDefaultState();
            BlockState beam = Blocks.STRIPPED_DARK_OAK_LOG.getDefaultState().with(PillarBlock.AXIS, alongX ? Direction.Axis.Z : Direction.Axis.X);
            for (int t = 3; t < length - 2; t += PROP_SPACING) {
                int x = alongX ? s.ax + t * step : s.ax, z = alongX ? s.az : s.az + t * step;
                int f = Math.round(s.fa + (s.fb - s.fa) * (float) t / length);
                if (Math.round(s.fa + (s.fb - s.fa) * (float) (t + 1) / length) != f) continue;
                int top = f + s.height;
                for (int side = -1; side <= 1; side += 2) {
                    int wx = alongX ? x : x + side, wz = alongX ? z + side : z;
                    if (!inChunk(wx, wz)) continue;
                    for (int y = f + 1; y <= top; y++) {
                        if (blocks.get(wx, y, wz).isAir()) blocks.put(wx, y, wz, post);
                    }
                }
                sconce(blocks, s, alongX, step, t + PROP_SPACING / 2, length);
                if (s.height < 4) continue;
                for (int w = -1; w <= 1; w++) {
                    int bx = alongX ? x : x + w, bz = alongX ? z + w : z;
                    if (inChunk(bx, bz) && blocks.get(bx, top, bz).isAir() && solid(blocks.get(bx, top + 1, bz))) blocks.put(bx, top, bz, beam);
                }
            }
        }

        // a burnt-out orc sconce on one wall, half the time
        private void sconce(BlockBuffer blocks, Segment s, boolean alongX, int step, int t, int length) {
            if (t >= length - 1) return;
            int x = alongX ? s.ax + t * step : s.ax, z = alongX ? s.az : s.az + t * step;
            long h = hash(seed, x, z, 0x5C0);
            if ((h & 1) == 0) return;
            int side = (h & 2) == 0 ? 1 : -1;
            int f = Math.round(s.fa + (s.fb - s.fa) * (float) t / length);
            int tx = alongX ? x : x + side, tz = alongX ? z + side : z;
            int wx = alongX ? x : x + 2 * side, wz = alongX ? z + 2 * side : z;
            int y = f + 2;
            if (!inChunk(tx, tz) || !blocks.get(tx, y, tz).isAir() || !solid(blocks.get(wx, y, wz))) return;
            Direction facing = alongX ? (side > 0 ? Direction.NORTH : Direction.SOUTH) : (side > 0 ? Direction.WEST : Direction.EAST);
            blocks.put(tx, y, tz, DecorativeBlockRegistryME.ORCISH_WALL_SCONCE.getDefaultState()
                    .with(MEWallTorchBlock.LIT, false).with(MEWallTorchBlock.FACING, facing));
        }

        private void camp(Chunk chunk, BlockBuffer blocks, Camp camp, BlockPos.Mutable pos) {
            java.util.Random random = new java.util.Random(hash(seed, camp.x, camp.z, 0xCA3));
            // the floor under the camp's centre nearest the height it was laid out at, the fire on it; no floor, no camp
            int floor = Integer.MIN_VALUE;
            for (int d = 0; d <= CAMP_FLOOR_REACH && floor == Integer.MIN_VALUE; d++) {
                if (standable(blocks, camp.x, camp.floor - d, camp.z)) floor = camp.floor - d;
                else if (d > 0 && standable(blocks, camp.x, camp.floor + d, camp.z)) floor = camp.floor + d;
            }
            if (floor == Integer.MIN_VALUE) return;
            place(chunk, blocks, camp.x, floor + 1, camp.z, Blocks.CAMPFIRE.getDefaultState().with(CampfireBlock.LIT, false), null, pos);
            int bedrolls = 2 + random.nextInt(2);
            for (int i = 0; i < bedrolls; i++) {
                int[] at = spot(random, camp, floor, blocks);
                if (at == null) continue;
                place(chunk, blocks, at[0], at[1], at[2], Blocks.BROWN_CARPET.getDefaultState(), null, pos);
                int ox = random.nextBoolean() ? 1 : 0;
                place(chunk, blocks, at[0] + ox, at[1], at[2] + 1 - ox, (camp.dwarf ? Blocks.GRAY_CARPET : Blocks.BLACK_CARPET).getDefaultState(), null, pos);
            }
            Identifier[] supplies = camp.dwarf ? new Identifier[]{DWARF_SUPPLIES, DWARF_TOOLS} : new Identifier[]{ORC_SUPPLIES, ORC_FOOD};
            for (Identifier loot : supplies) {
                int[] at = spot(random, camp, floor, blocks);
                if (at != null) place(chunk, blocks, at[0], at[1], at[2], Blocks.BARREL.getDefaultState(), loot, pos);
            }
            int[] hoard = spot(random, camp, floor, blocks);
            if (hoard != null) place(chunk, blocks, hoard[0], hoard[1], hoard[2], Blocks.CHEST.getDefaultState(), camp.dwarf ? DWARF_HOARD : ORC_HOARD, pos);
            int dead = 2 + random.nextInt(3);
            for (int i = 0; i < dead; i++) {
                int[] at = spot(random, camp, floor, blocks);
                if (at == null) continue;
                BlockState body = (camp.dwarf ? DecorativeBlockRegistryME.SKELETON : DecorativeBlockRegistryME.ORC_SKELETON).getDefaultState()
                        .with(SkeletonBlock.POSE, 1 + random.nextInt(6))
                        .with(SkeletonBlock.HORIZONTAL_FACING, FACINGS[random.nextInt(4)]);
                if (place(chunk, blocks, at[0], at[1], at[2], body, null, pos)) {
                    ArmedRemains.mark(chunk, pos.set(at[0], at[1], at[2]), body, camp.dwarf ? ArmedRemains.MORIA : ArmedRemains.ORC_CAMP, random.nextLong());
                }
            }
        }

        private static boolean standable(BlockBuffer blocks, int x, int y, int z) {
            return solid(blocks.get(x, y, z)) && blocks.get(x, y + 1, z).isAir() && blocks.get(x, y + 2, z).isAir();
        }

        // an empty spot on the camp's floor, or null after a few tries
        private int[] spot(java.util.Random random, Camp camp, int floor, BlockBuffer blocks) {
            for (int i = 0; i < 8; i++) {
                int x = camp.x + random.nextInt(2 * camp.half + 1) - camp.half;
                int z = camp.z + random.nextInt(2 * camp.half + 1) - camp.half;
                if (Math.abs(x - camp.x) <= 1 && Math.abs(z - camp.z) <= 1) continue;
                for (int y = floor + 2; y >= floor - 2; y--) {
                    if (blocks.get(x, y + 1, z).isAir() && blocks.get(x, y + 2, z).isAir() && solid(blocks.get(x, y, z))) return new int[]{x, y + 1, z};
                }
            }
            return null;
        }

        private boolean place(Chunk chunk, BlockBuffer blocks, int x, int y, int z, BlockState state, Identifier loot, BlockPos.Mutable pos) {
            if (!inChunk(x, z) || !blocks.get(x, y, z).isAir() || !solid(blocks.get(x, y - 1, z))) return false;
            blocks.put(x, y, z, state);
            if (loot != null) {
                NbtCompound nbt = new NbtCompound();
                nbt.putString("id", state.isOf(Blocks.CHEST) ? "minecraft:chest" : "minecraft:barrel");
                nbt.putInt("x", x);
                nbt.putInt("y", y);
                nbt.putInt("z", z);
                nbt.putString("LootTable", loot.toString());
                nbt.putLong("LootTableSeed", hash(seed, x, z, y));
                chunk.addPendingBlockEntityNbt(nbt);
            }
            return true;
        }
    }

    private static long hash(long seed, long a, long b, long c) {
        long h = seed ^ a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ h >>> 29;
    }
}

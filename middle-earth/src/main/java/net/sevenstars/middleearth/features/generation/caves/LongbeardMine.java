package net.sevenstars.middleearth.features.generation.caves;

import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Properties;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructureLiquidSettings;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.structure.pool.SinglePoolElement;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.CheckedRandom;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.chunkgen.CaveProbe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * The mines under the Longbeard fortresses. A Hall, Hold or Deep is assembled as usual; every jigsaw of it that asks for
 * the pool longbeards/mine/start (the plug at the bottom of a mine entrance room's floor hole) gets a laddered shaft down
 * to a hub, and one mine grows from all the hubs together with Lex's dwarf mine pieces, worked and lit rather than aged.
 * Bigger fortresses get bigger, deeper mines. Where entrances end up in separate parts of the mine, a hewn passage with
 * stairs joins them, so a fortress has one mine however many ways lead into it.
 */
public final class LongbeardMine {
    public enum Tier {
        HALL(20, 30, 1, 40), HOLD(60, 100, 2, 64), DEEP(150, 250, 3, 100);

        final int minPieces;
        final int maxPieces;
        final int levels;
        final int reach; // blocks from the nearest hub

        Tier(int minPieces, int maxPieces, int levels, int reach) {
            this.minPieces = minPieces;
            this.maxPieces = maxPieces;
            this.levels = levels;
            this.reach = reach;
        }
    }

    private static final Identifier PLUG_POOL = MiddleEarth.id("longbeards/mine/start");
    private static final String MISTY = "misty/dwarf_mine/";
    private static final String OURS = "longbeards/mine/";
    private static final Identifier MINE_CORRIDOR = MiddleEarth.id("mine_corridor");
    private static final Identifier LADDER = MiddleEarth.id("spruce_ladder");

    private static final int SHAFT_DEPTH = 10; // hub origin this far under the plug
    private static final int HUB_TRIES = 3;
    private static final int HUB_STEP = 4; // a hub that would cut the fortress tries this much deeper
    private static final int HUB_HALF = 4; // the hub is 9 by 9
    private static final int HUB_HEIGHT = 4;
    private static final int LEVEL_DROP = 18; // a level piece takes the mine about this far down
    private static final int LEVEL_SLACK = 2;

    // growth, as in Lex's mines
    private static final int MAX_WAVES = 30;
    private static final int MAX_EMPTY_WAVES = 3;
    private static final int WAVE_STARTS_MIN = 6;
    private static final int WAVE_STARTS_SPREAD = 7;
    private static final int WAVE_SIZE_MIN = 8;
    private static final int WAVE_SIZE_SPREAD = 9;
    private static final int WAVE_MIN_PIECES = 2;
    private static final int WAVE_JITTER = 32;
    private static final int LOW_BAND = 2;
    private static final int VERTICAL_RISE = 6;
    private static final int SEAL_ROUNDS = 8;
    private static final int CAP_ROUNDS = 24;
    private static final int ROCK_CELLS = 6;
    private static final int JOIN_MAX = 4;
    private static final int TUNNEL_HEIGHT = 3;

    // connectors
    private static final int CONNECT_TRIES = 16; // closest pairs of open ends tried per cut-off part
    private static final int LEAD = 2; // straight cells out of and into an opening before any turn or stair

    private static final int RANDOM_SALT = 7100;
    private static final int TARGET_SALT = 7200;
    private static final int WAVE_ORDER_SALT = 7300;
    private static final int WAVE_STARTS_SALT = 7400;
    private static final int WAVE_SIZE_SALT = 7500;
    private static final int WAVE_LAYOUT_SALT = 7600;
    private static final int HUB_SALT = 7700;
    private static final int ATTACH_WAVE_BASE = 100;
    private static final int END_SALT = 8000;
    private static final int CAP_END_SALT = 8500;
    private static final int CAP_PLUG_SALT = 8600;
    private static final int MASK_8 = 0xFF;
    private static final int MASK_16 = 0xFFFF;

    private record Plug(BlockPos pos, PoolStructurePiece room) {
    }

    private final Structure.Context context;
    private final Tier tier;
    private final StructureTemplateManager manager;
    private final Registry<StructurePool> pools;
    private final UnaryOperator<RegistryKey<StructurePool>> poolMap;
    private final List<BlockBox> fortress = new ArrayList<>();
    private final List<BlockPos> hubCentres = new ArrayList<>();
    private final MineSession session;
    private int topY = Integer.MIN_VALUE;
    private int bottomY = Integer.MAX_VALUE;
    private int roots;

    private LongbeardMine(Structure.Context context, Tier tier, List<StructurePiece> structure) {
        this.context = context;
        this.tier = tier;
        this.manager = context.structureTemplateManager();
        this.pools = context.dynamicRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        this.poolMap = poolMap(tier);
        for (StructurePiece piece : structure) fortress.add(piece.getBoundingBox());
        this.session = new MineSession(context, new CaveProbe(context.seed(), context.world()), this::outOfBounds);
    }

    /** The tier of a Longbeard fortress, or null for any other structure. */
    public static Tier tierOf(Structure.Context context, Structure structure) {
        Identifier id = context.dynamicRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getId(structure);
        if (id == null || !id.getNamespace().equals(MiddleEarth.MOD_ID)) return null;
        return switch (id.getPath()) {
            case "longbeards_hall" -> Tier.HALL;
            case "longbeards_hold" -> Tier.HOLD;
            case "longbeards_deep" -> Tier.DEEP;
            default -> null;
        };
    }

    /** A piece of a mine: kept out of the fortress's terrain adaptation, which would carve the rock around it. */
    public static boolean isMineElement(StructurePoolElement element) {
        return element instanceof SinglePoolElement single && single.location.left().map(id -> id.getPath().startsWith(MISTY)).orElse(false);
    }

    /** The mine pieces for the fortress assembled from these pieces, in the order they are to be placed (after the fortress's). */
    public static List<StructurePiece> grow(Structure.Context context, Tier tier, List<StructurePiece> structure) {
        return new LongbeardMine(context, tier, structure).build(structure);
    }

    // a mine's pieces name Lex's pools; they draw from our copies, and a one-level mine swaps its level and stair exits for corridors
    private static UnaryOperator<RegistryKey<StructurePool>> poolMap(Tier tier) {
        return key -> {
            Identifier id = key.getValue();
            if (!id.getNamespace().equals(MiddleEarth.MOD_ID) || !id.getPath().startsWith(MISTY)) return key;
            String name = id.getPath().substring(MISTY.length());
            if (tier.levels == 1 && (name.equals("levels") || name.equals("stairs"))) name = "corridors";
            return RegistryKey.of(RegistryKeys.TEMPLATE_POOL, MiddleEarth.id(OURS + name));
        };
    }

    private RegistryEntry<StructurePool> pool(String name) {
        return pools.getOrThrow(RegistryKey.of(RegistryKeys.TEMPLATE_POOL, MiddleEarth.id(OURS + name)));
    }

    private List<StructurePiece> build(List<StructurePiece> structure) {
        List<Plug> plugs = plugs(structure);
        if (plugs.isEmpty()) return List.of();
        List<StructurePiece> all = new ArrayList<>();
        List<StructurePiece> shafts = new ArrayList<>();
        for (Plug plug : plugs) {
            PoolStructurePiece hub = hub(plug, all);
            if (hub == null) continue;
            all.add(hub);
            BlockBox box = hub.getBoundingBox();
            hubCentres.add(new BlockPos(box.getCenter().getX(), box.getMinY() + 1, box.getCenter().getZ()));
            topY = Math.max(topY, box.getMaxY());
            bottomY = Math.min(bottomY, box.getMinY() - (tier.levels - 1) * LEVEL_DROP - LEVEL_SLACK);
            shafts.add(shaft(plug, box.getMinY() + 1));
        }
        roots = all.size();
        if (roots == 0) return List.of();

        Set<BlockPos> joined = new HashSet<>();
        grow(all);
        joinNearbyEnds(all, joined);
        if (roots > 1) connect(all, joined);
        sealLevels(all, joined);
        capOpenings(all, joined);

        List<StructurePiece> result = new ArrayList<>(all);
        result.addAll(shafts);
        return result;
    }

    // every jigsaw of the fortress that asks for the mine, in a fixed order
    private List<Plug> plugs(List<StructurePiece> structure) {
        List<Plug> plugs = new ArrayList<>();
        for (StructurePiece piece : structure) {
            if (!(piece instanceof PoolStructurePiece room)) continue;
            for (StructureTemplate.JigsawBlockInfo jigsaw : room.getPoolElement().getStructureBlockInfos(manager, room.getPos(), room.getRotation(), Random.create(0))) {
                if (PLUG_POOL.equals(jigsaw.pool().getValue())) plugs.add(new Plug(jigsaw.info().pos(), room));
            }
        }
        plugs.sort(Comparator.comparingLong(plug -> plug.pos().asLong()));
        return plugs;
    }

    // the hub under a plug, centred on it, lower down when it would cut into the fortress or another hub
    private PoolStructurePiece hub(Plug plug, List<StructurePiece> hubs) {
        StructurePoolElement element = pool("hub").value().getRandomElement(random(plug.pos(), HUB_SALT));
        for (int t = 0; t < HUB_TRIES; t++) {
            BlockPos origin = new BlockPos(plug.pos().getX() - HUB_HALF, plug.pos().getY() - SHAFT_DEPTH - t * HUB_STEP, plug.pos().getZ() - HUB_HALF);
            BlockBox box = element.getBoundingBox(manager, origin, BlockRotation.NONE);
            if (overlaps(box, fortress) || overlaps(box, boxesOf(hubs))) continue;
            return new PoolStructurePiece(manager, element, origin, element.getGroundLevelDelta(), BlockRotation.NONE, box, StructureLiquidSettings.APPLY_WATERLOGGING);
        }
        return null;
    }

    // the shaft from the plug to the hub floor: straight down under the room's floor hole, carrying on the room's ladder
    private MineShaftPiece shaft(Plug plug, int footY) {
        BlockPos ladder = plug.pos().up();
        Direction facing = Direction.NORTH;
        List<Long> hole = new ArrayList<>();
        if (plug.room().getPoolElement() instanceof SinglePoolElement single && single.location.left().isPresent()) {
            StructureTemplate template = manager.getTemplateOrBlank(single.location.left().get());
            StructurePlacementData placement = new StructurePlacementData().setRotation(plug.room().getRotation());
            for (StructureTemplate.StructureBlockInfo info : template.getInfosForBlock(plug.room().getPos(), placement, Blocks.AIR)) {
                if (info.pos().getY() == plug.pos().getY() + 1 && near(info.pos(), plug.pos())) hole.add(BlockPos.asLong(info.pos().getX(), 0, info.pos().getZ()));
            }
            StructureTemplate.StructureBlockInfo lowest = null;
            for (Identifier id : List.of(LADDER, Registries.BLOCK.getId(Blocks.LADDER))) {
                for (StructureTemplate.StructureBlockInfo info : template.getInfosForBlock(plug.room().getPos(), placement, Registries.BLOCK.get(id))) {
                    if (!near(info.pos(), plug.pos())) continue;
                    if (lowest == null || info.pos().getY() < lowest.pos().getY()) lowest = info;
                }
            }
            if (lowest != null) {
                ladder = lowest.pos();
                facing = lowest.state().rotate(plug.room().getRotation()).get(Properties.HORIZONTAL_FACING);
            }
        }
        // the hole always spans the plug and the ladder, whatever the template saved as air there
        for (int x = Math.min(plug.pos().getX(), ladder.getX()); x <= Math.max(plug.pos().getX(), ladder.getX()); x++) {
            for (int z = Math.min(plug.pos().getZ(), ladder.getZ()); z <= Math.max(plug.pos().getZ(), ladder.getZ()); z++) {
                long column = BlockPos.asLong(x, 0, z);
                if (!hole.contains(column)) hole.add(column);
            }
        }
        return new MineShaftPiece(plug.pos(), footY, hole.stream().mapToLong(Long::longValue).toArray(), ladder, facing, LADDER); // every mine ladder is the entrance's spruce one
    }

    private static boolean near(BlockPos pos, BlockPos plug) {
        return Math.abs(pos.getX() - plug.getX()) <= 2 && Math.abs(pos.getZ() - plug.getZ()) <= 2;
    }

    // between the hubs' tops and as many levels under them as the tier has, near a hub, clear of the fortress
    private boolean outOfBounds(BlockBox box) {
        if (box.getMaxY() > topY || box.getMinY() < bottomY) return true;
        int x = (box.getMinX() + box.getMaxX()) / 2;
        int z = (box.getMinZ() + box.getMaxZ()) / 2;
        long reach = (long) tier.reach * tier.reach;
        for (BlockPos hub : hubCentres) {
            long dx = x - hub.getX();
            long dz = z - hub.getZ();
            if (dx * dx + dz * dz <= reach) return false;
        }
        return true;
    }

    private ChunkRandom random(BlockPos pos, int salt) {
        ChunkRandom random = new ChunkRandom(new CheckedRandom(0L));
        random.setRegionSeed(context.seed(), pos.getX(), pos.getZ(), RANDOM_SALT + salt);
        return random;
    }

    private List<StructurePiece> assemble(String pool, BlockPos opening, Direction out, int size, int limit, List<BlockBox> taken, JigsawAssembler.Fit accept, JigsawAssembler.Fit acceptEnd, int salt) {
        List<BlockBox> blocked = new ArrayList<>(fortress);
        blocked.addAll(taken);
        return JigsawAssembler.assemble(context, pool(pool), Optional.of(MINE_CORRIDOR), Optional.of(out.getOpposite()), opening.offset(out), size, limit, blocked,
                accept, acceptEnd, random(opening, salt), poolMap);
    }

    // waves from the open ends of the mine, those farthest from every hub first, until the tier's piece count is reached
    private void grow(List<StructurePiece> all) {
        BlockPos first = hubCentres.getFirst();
        int target = tier.minPieces + (MistyCaves.mix(first.getX(), first.getZ(), TARGET_SALT) & MASK_16) % (tier.maxPieces - tier.minPieces + 1);
        List<BlockBox> taken = boxesOf(all);
        int empty = 0;
        for (int wave = 0; wave < MAX_WAVES && all.size() < target && empty < MAX_EMPTY_WAVES; wave++) {
            MineOpenings openings = new MineOpenings(session, all);
            List<Integer> open = new ArrayList<>();
            for (int i = 0; i < openings.size(); i++) {
                Direction out = openings.facings.get(i);
                if (out.getAxis() == Direction.Axis.Y || openings.connected(i)) continue;
                BlockPos front = openings.positions.get(i).offset(out);
                if (session.probe.solid(front.getX(), front.getY() - 1, front.getZ())) open.add(i);
            }
            int w = wave;
            open.sort(Comparator.comparingLong(i -> {
                BlockPos pos = openings.positions.get(i);
                return -nearestHub(pos) + (MistyCaves.mix(pos.getX(), pos.getZ(), WAVE_ORDER_SALT + w) & (WAVE_JITTER - 1));
            }));
            int starts = WAVE_STARTS_MIN + (MistyCaves.mix(first.getX(), first.getZ(), WAVE_STARTS_SALT + wave) & MASK_8) % WAVE_STARTS_SPREAD;
            int added = 0;
            for (int n = 0; n < Math.min(starts, open.size()) && all.size() < target; n++) {
                int index = open.get(n);
                BlockPos opening = openings.positions.get(index);
                Optional<List<StructurePiece>> layout = layoutFrom(opening, openings.facings.get(index), wave, target - all.size(), taken, session::fits);
                if (layout.isEmpty()) continue;
                addAll(all, taken, layout.get());
                added += layout.get().size();
            }
            empty = added == 0 ? empty + 1 : 0;
        }
    }

    private long nearestHub(BlockPos pos) {
        long best = Long.MAX_VALUE;
        for (BlockPos hub : hubCentres) {
            long dx = pos.getX() - hub.getX();
            long dz = pos.getZ() - hub.getZ();
            best = Math.min(best, (long) Math.sqrt(dx * dx + dz * dz));
        }
        return best;
    }

    private Optional<List<StructurePiece>> layoutFrom(BlockPos opening, Direction out, int wave, int limit, List<BlockBox> taken, JigsawAssembler.Fit accept) {
        int size = WAVE_SIZE_MIN + (MistyCaves.mix(opening.getX(), opening.getZ(), WAVE_SIZE_SALT + wave) & MASK_8) % WAVE_SIZE_SPREAD;
        List<StructurePiece> pieces = assemble("corridors", opening, out, size, limit, taken, accept, session::capFits, WAVE_LAYOUT_SALT + wave);
        return pieces.size() >= WAVE_MIN_PIECES ? Optional.of(pieces) : Optional.empty();
    }

    // two ends facing each other across a block or three of rock are joined by a short tunnel
    private void joinNearbyEnds(List<StructurePiece> all, Set<BlockPos> joined) {
        MineOpenings openings = new MineOpenings(session, all);
        List<StructurePiece> tunnels = new ArrayList<>();
        for (int i = 0; i < openings.size(); i++) {
            Direction out = openings.facings.get(i);
            BlockPos opening = openings.positions.get(i);
            if (out.getAxis() == Direction.Axis.Y || openings.connected(i) || joined.contains(opening)) continue;
            for (int distance = 2; distance <= JOIN_MAX; distance++) {
                int other = openings.indexAt(opening.offset(out, distance));
                if (other < 0 || openings.facings.get(other) != out.getOpposite() || openings.owners.get(other).equals(openings.owners.get(i)) || joined.contains(openings.positions.get(other))) continue;
                MineTunnelPiece tunnel = tunnel(opening, out, distance - 1, opening.getY() - 1);
                if (!rockUnder(tunnel.getBoundingBox())) break;
                link(all.get(openings.owners.get(i)), all.get(openings.owners.get(other)), tunnel);
                tunnels.add(tunnel);
                joined.add(opening);
                joined.add(openings.positions.get(other));
                break;
            }
        }
        all.addAll(tunnels);
    }

    private void link(StructurePiece a, StructurePiece b, StructurePiece between) {
        session.links.computeIfAbsent(a, key -> new ArrayList<>()).add(between);
        session.links.computeIfAbsent(b, key -> new ArrayList<>()).add(between);
        session.links.computeIfAbsent(between, key -> new ArrayList<>()).add(a);
        session.links.get(between).add(b);
    }

    private static MineTunnelPiece tunnel(BlockPos opening, Direction out, int to, int floorY) {
        BlockPos first = opening.offset(out, 1);
        BlockPos last = opening.offset(out, to);
        int sideX = Math.abs(out.getOffsetZ());
        int sideZ = Math.abs(out.getOffsetX());
        return new MineTunnelPiece(new BlockBox(
                Math.min(first.getX(), last.getX()) - sideX, floorY, Math.min(first.getZ(), last.getZ()) - sideZ,
                Math.max(first.getX(), last.getX()) + sideX, floorY + TUNNEL_HEIGHT, Math.max(first.getZ(), last.getZ()) + sideZ));
    }

    private boolean rockUnder(BlockBox box) {
        for (int x = box.getMinX(); x <= box.getMaxX(); x++) {
            for (int z = box.getMinZ(); z <= box.getMaxZ(); z++) {
                if (!session.probe.solid(x, box.getMinY() - 1, z)) return false;
            }
        }
        return true;
    }

    // every hub's part of the mine joined to the first hub's: the closest pair of open ends that a stepped passage can join
    private void connect(List<StructurePiece> all, Set<BlockPos> joined) {
        for (int pass = 0; pass < roots; pass++) {
            int[] part = parts(all);
            int apart = -1;
            for (int r = 1; r < roots; r++) {
                if (part[r] != part[0]) {
                    apart = r;
                    break;
                }
            }
            if (apart < 0) return;
            MineOpenings openings = new MineOpenings(session, all);
            List<Integer> main = new ArrayList<>();
            List<Integer> cut = new ArrayList<>();
            for (int i = 0; i < openings.size(); i++) {
                if (openings.facings.get(i).getAxis() == Direction.Axis.Y || openings.connected(i) || joined.contains(openings.positions.get(i))) continue;
                int owner = part[openings.owners.get(i)];
                if (owner == part[0]) main.add(i);
                else if (owner == part[apart]) cut.add(i);
            }
            List<int[]> pairs = new ArrayList<>();
            for (int a : cut) {
                for (int b : main) pairs.add(new int[]{a, b, (int) Math.min(Integer.MAX_VALUE, openings.positions.get(a).getManhattanDistance(openings.positions.get(b)))});
            }
            pairs.sort(Comparator.comparingInt(pair -> pair[2]));
            boolean done = false;
            for (int n = 0; n < Math.min(CONNECT_TRIES, pairs.size()) && !done; n++) {
                int a = pairs.get(n)[0];
                int b = pairs.get(n)[1];
                List<int[]> path = route(openings.positions.get(a), openings.facings.get(a), openings.positions.get(b), openings.facings.get(b));
                if (path == null) continue;
                MineConnectorPiece connector = new MineConnectorPiece(path);
                link(all.get(openings.owners.get(a)), all.get(openings.owners.get(b)), connector);
                all.add(connector);
                joined.add(openings.positions.get(a));
                joined.add(openings.positions.get(b));
                done = true;
            }
            if (!done) return; // this entrance keeps its own mine
        }
    }

    // which part of the mine each piece belongs to, numbered by the first piece reached in it
    private int[] parts(List<StructurePiece> all) {
        int[] part = new int[all.size()];
        java.util.Arrays.fill(part, -1);
        Map<StructurePiece, Integer> indices = indices(all);
        MineOpenings openings = new MineOpenings(session, all);
        Map<BlockPos, Integer> at = new HashMap<>();
        for (int j = 0; j < openings.size(); j++) at.put(openings.positions.get(j), openings.owners.get(j));
        for (int start = 0; start < all.size(); start++) {
            if (part[start] >= 0) continue;
            Deque<Integer> queue = new ArrayDeque<>();
            queue.add(start);
            part[start] = start;
            while (!queue.isEmpty()) {
                int index = queue.poll();
                for (int next : neighbours(all, indices, openings, at, index)) {
                    if (part[next] >= 0) continue;
                    part[next] = start;
                    queue.add(next);
                }
            }
        }
        return part;
    }

    private List<Integer> neighbours(List<StructurePiece> all, Map<StructurePiece, Integer> indices, MineOpenings openings, Map<BlockPos, Integer> at, int index) {
        List<Integer> result = new ArrayList<>();
        for (StructurePiece linked : session.links.getOrDefault(all.get(index), List.of())) {
            Integer other = indices.get(linked);
            if (other != null) result.add(other);
        }
        for (int j = openings.from(index); j < openings.to(index); j++) {
            Integer other = at.get(openings.positions.get(j).offset(openings.facings.get(j)));
            if (other != null) result.add(other);
        }
        return result;
    }

    private static Map<StructurePiece, Integer> indices(List<StructurePiece> all) {
        Map<StructurePiece, Integer> indices = new IdentityHashMap<>();
        for (int i = 0; i < all.size(); i++) indices.put(all.get(i), i);
        return indices;
    }

    // Cells of a passage from one opening to another: straight out of the first, along one axis and then the other, straight
    // into the second. The floor climbs or drops a block per cell on the straight runs, never on a turn. Null when the
    // runs are too short for the height between them, or the passage would cut the fortress or leave the mine's bounds.
    private List<int[]> route(BlockPos from, Direction fromFacing, BlockPos to, Direction toFacing) {
        List<BlockPos> line = new ArrayList<>();
        BlockPos start = from.offset(fromFacing);
        BlockPos end = to.offset(toFacing);
        for (int i = 0; i < LEAD; i++) line.add(start.offset(fromFacing, i));
        BlockPos turnFrom = line.getLast();
        BlockPos turnTo = end.offset(toFacing, LEAD - 1);
        BlockPos cursor = turnFrom;
        boolean xFirst = fromFacing.getAxis() == Direction.Axis.X;
        for (int leg = 0; leg < 2; leg++) {
            boolean alongX = (leg == 0) == xFirst;
            int goal = alongX ? turnTo.getX() : turnTo.getZ();
            while ((alongX ? cursor.getX() : cursor.getZ()) != goal) {
                int now = alongX ? cursor.getX() : cursor.getZ();
                cursor = alongX ? cursor.add(Integer.signum(goal - now), 0, 0) : cursor.add(0, 0, Integer.signum(goal - now));
                line.add(cursor);
            }
        }
        for (int i = LEAD - 2; i >= 0; i--) line.add(end.offset(toFacing, i));
        if (line.size() > tier.reach * 2) return null;

        int floor = from.getY() - 1;
        int goalFloor = to.getY() - 1;
        List<int[]> path = new ArrayList<>();
        for (int i = 0; i < line.size(); i++) {
            BlockPos cell = line.get(i);
            int facing = -1;
            boolean straight = i >= LEAD && i < line.size() - LEAD && i > 0 && i + 1 < line.size()
                    && sameStep(line.get(i - 1), cell, line.get(i + 1));
            if (straight && floor != goalFloor) {
                Direction move = Direction.fromVector(cell.getX() - line.get(i - 1).getX(), 0, cell.getZ() - line.get(i - 1).getZ(), null);
                if (move == null) return null;
                if (goalFloor > floor) {
                    floor++;
                    facing = move.getHorizontalQuarterTurns();
                    path.add(new int[]{cell.getX(), floor, cell.getZ(), facing});
                } else {
                    path.add(new int[]{cell.getX(), floor, cell.getZ(), move.getOpposite().getHorizontalQuarterTurns()});
                    floor--;
                }
                continue;
            }
            path.add(new int[]{cell.getX(), floor, cell.getZ(), facing});
        }
        if (floor != goalFloor) return null;
        for (int[] cell : path) {
            BlockBox box = new BlockBox(cell[0] - 1, cell[1], cell[2] - 1, cell[0] + 1, cell[1] + 4, cell[2] + 1);
            if (overlaps(box, fortress) || session.outOfBounds(box)) return null;
        }
        return path;
    }

    private static boolean sameStep(BlockPos before, BlockPos cell, BlockPos after) {
        return cell.getX() - before.getX() == after.getX() - cell.getX() && cell.getZ() - before.getZ() == after.getZ() - cell.getZ();
    }

    // a level piece's exits lead somewhere or the piece goes, as in Lex's mines
    private void sealLevels(List<StructurePiece> all, Set<BlockPos> joined) {
        for (int round = 0; round < SEAL_ROUNDS; round++) {
            MineOpenings openings = new MineOpenings(session, all);
            List<BlockBox> taken = boxesOf(all);
            boolean changed = false;
            for (int piece = roots; piece < all.size() && !changed; piece++) {
                changed = sealPiece(all, joined, openings, taken, piece, round);
            }
            if (!changed) return;
        }
    }

    private boolean sealPiece(List<StructurePiece> all, Set<BlockPos> joined, MineOpenings openings, List<BlockBox> taken, int piece, int round) {
        List<Integer> own = new ArrayList<>();
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int j = openings.from(piece); j < openings.to(piece); j++) {
            if (openings.facings.get(j).getAxis() == Direction.Axis.Y) continue;
            own.add(j);
            lowest = Math.min(lowest, openings.positions.get(j).getY());
            highest = Math.max(highest, openings.positions.get(j).getY());
        }
        if (highest - lowest < VERTICAL_RISE) return false;
        List<Integer> low = new ArrayList<>();
        List<Integer> high = new ArrayList<>();
        for (int j : own) {
            if (openings.positions.get(j).getY() <= lowest + LOW_BAND) low.add(j);
            if (openings.positions.get(j).getY() >= lowest + VERTICAL_RISE) high.add(j);
        }
        boolean required = low.size() == 1;
        boolean sealed = true;
        boolean changed = false;
        for (int j : high) {
            if (openings.connected(j) || joined.contains(openings.positions.get(j))) continue;
            if (attachSomething(openings.positions.get(j), openings.facings.get(j), taken, round, all)) {
                changed = true;
            } else if (required && high.size() == 1) {
                sealed = false;
            }
        }
        for (int j : low) {
            if (!required || openings.connected(j) || joined.contains(openings.positions.get(j))) continue;
            if (attachSomething(openings.positions.get(j), openings.facings.get(j), taken, round, all)) {
                changed = true;
            } else {
                sealed = false;
            }
        }
        if (!sealed) {
            removeWithOrphans(all, piece);
            changed = true;
        }
        return changed;
    }

    private boolean attachSomething(BlockPos opening, Direction out, List<BlockBox> taken, int round, List<StructurePiece> all) {
        Optional<List<StructurePiece>> layout = layoutFrom(opening, out, ATTACH_WAVE_BASE + round, Integer.MAX_VALUE, taken, session::capFits);
        if (layout.isEmpty()) {
            List<StructurePiece> end = assemble("ends", opening, out, 1, Integer.MAX_VALUE, taken, session::capFits, session::capFits, END_SALT + round);
            layout = end.isEmpty() ? Optional.empty() : Optional.of(end);
        }
        if (layout.isEmpty()) return false;
        addAll(all, taken, layout.get());
        return true;
    }

    // open ends facing rock get a dead end, or else a rubble plug; a piece that can take neither goes with what hangs off it
    private void capOpenings(List<StructurePiece> all, Set<BlockPos> joined) {
        for (int round = 0; round < CAP_ROUNDS; round++) {
            MineOpenings openings = new MineOpenings(session, all);
            List<BlockBox> taken = boxesOf(all);
            List<StructurePiece> added = new ArrayList<>();
            List<StructurePiece> doomed = new ArrayList<>();
            for (int i = 0; i < openings.size(); i++) {
                Direction out = openings.facings.get(i);
                BlockPos opening = openings.positions.get(i);
                if (out.getAxis() == Direction.Axis.Y || joined.contains(opening) || openings.connected(i) || !facesRock(opening, out, taken)) continue;
                List<StructurePiece> cap = assemble("ends", opening, out, 1, Integer.MAX_VALUE, taken, session::capFits, session::capFits, CAP_END_SALT);
                if (cap.isEmpty()) {
                    cap = assemble("plugs", opening, out, 1, Integer.MAX_VALUE, taken,
                            (box, origin, floor) -> session.inBand(box) && session.floored(box) && !overlaps(box, taken), session::capFits, CAP_PLUG_SALT);
                }
                if (cap.isEmpty() && openings.owners.get(i) >= roots) doomed.add(all.get(openings.owners.get(i)));
                cap.forEach(piece -> taken.add(piece.getBoundingBox()));
                added.addAll(cap);
            }
            all.addAll(added);
            if (doomed.isEmpty()) return;
            for (StructurePiece piece : doomed) {
                int index = all.indexOf(piece);
                if (index >= roots) removeWithOrphans(all, index);
            }
        }
    }

    private boolean facesRock(BlockPos opening, Direction out, List<BlockBox> taken) {
        BlockPos front = opening.offset(out);
        int sideX = out.getOffsetZ();
        int sideZ = out.getOffsetX();
        int solid = 0;
        int piece = 0;
        for (int side = -1; side <= 1; side++) {
            for (int up = 0; up <= 2; up++) {
                int x = front.getX() + sideX * side;
                int y = front.getY() + up;
                int z = front.getZ() + sideZ * side;
                boolean inside = false;
                for (BlockBox box : taken) {
                    if (box.contains(x, y, z)) {
                        inside = true;
                        break;
                    }
                }
                if (inside) piece++;
                else if (session.probe.solid(x, y, z)) solid++;
            }
        }
        return piece < ROCK_CELLS && solid >= ROCK_CELLS;
    }

    // drops the piece and whatever no hub reaches any more without it
    private void removeWithOrphans(List<StructurePiece> all, int index) {
        List<StructurePiece> before = reachable(all);
        session.links.remove(all.remove(index));
        Set<StructurePiece> after = Collections.newSetFromMap(new IdentityHashMap<>());
        after.addAll(reachable(all));
        for (StructurePiece piece : before) {
            if (!after.contains(piece)) all.remove(piece);
        }
    }

    private List<StructurePiece> reachable(List<StructurePiece> all) {
        List<StructurePiece> result = new ArrayList<>();
        if (all.isEmpty()) return result;
        Map<StructurePiece, Integer> indices = indices(all);
        MineOpenings openings = new MineOpenings(session, all);
        Map<BlockPos, Integer> at = new HashMap<>();
        for (int j = 0; j < openings.size(); j++) at.put(openings.positions.get(j), openings.owners.get(j));
        boolean[] seen = new boolean[all.size()];
        Deque<Integer> queue = new ArrayDeque<>();
        for (int r = 0; r < Math.min(roots, all.size()); r++) {
            seen[r] = true;
            queue.add(r);
        }
        while (!queue.isEmpty()) {
            int index = queue.poll();
            result.add(all.get(index));
            for (int next : neighbours(all, indices, openings, at, index)) {
                if (seen[next]) continue;
                seen[next] = true;
                queue.add(next);
            }
        }
        return result;
    }

    private static List<BlockBox> boxesOf(List<StructurePiece> pieces) {
        List<BlockBox> boxes = new ArrayList<>(pieces.size());
        pieces.forEach(piece -> boxes.add(piece.getBoundingBox()));
        return boxes;
    }

    private static void addAll(List<StructurePiece> all, List<BlockBox> taken, List<StructurePiece> pieces) {
        pieces.forEach(piece -> taken.add(piece.getBoundingBox()));
        all.addAll(pieces);
    }

    private static boolean overlaps(BlockBox box, List<BlockBox> others) {
        for (BlockBox other : others) {
            if (box.intersects(other)) return true;
        }
        return false;
    }
}

package net.sevenstars.middleearth.features.generation.ruins;

import net.minecraft.block.JigsawBlock;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructureLiquidSettings;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.structure.pool.EmptyPoolElement;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Lays out the Himring fortress from its jigsaw templates, with its own rules where plain jigsaw growth can't promise
// what the ruin needs. The core (walls, keep, gatehouses, well) is centred on the crown; each building plot of the core
// takes a different outbuilding; the keep's stair and the well shaft drop to the first level. Each of the three levels
// then grows rooms and corridors out from its entrances, and must also place its way on: the stairwell to the level
// below, or on the last level the vault, as far from where the level was entered as it fits. Doors left open are
// joined to a door that meets them, or capped with rubble. A level that can't place its way on is laid again. Last,
// where a Catacombs piece lies over a Drowned Deep piece, its floor may rot through into the water (HimringBreakthroughPiece)
final class HimringAssembler {
    static final Identifier DOOR = MiddleEarth.id("himring_door");
    // a stairwell's lower door: leads on like a door, but no door above can join to it
    private static final Identifier FOOT = MiddleEarth.id("himring_stair_foot");
    private static final Identifier CENTER = MiddleEarth.id("himring_center");
    private static final RegistryKey<StructurePool> CORE = pool("core");
    private static final RegistryKey<StructurePool> OUTBUILDINGS = pool("outbuildings");
    private static final RegistryKey<StructurePool> CAPS = pool("caps");
    private static final int LEVEL_TRIES = 6;
    private static final int MAX_PIECES = 70;
    private static final int SAME_ROOM_MAX = 2;
    private static final int WALL_CLEARANCE = 3;   // rock kept between a piece and the hillside
    private static final float ROOM_CHANCE = 0.5f;
    private static final int ONWARD_REACH = 18;    // how far past a level's edge its way on may stand: one stairwell's length
    private static final int BREAKTHROUGHS = 2;
    private static final int OVERLAP_MIN = 5;
    private static final StructureLiquidSettings LIQUIDS = StructureLiquidSettings.IGNORE_WATERLOGGING;

    private record Level(RegistryKey<StructurePool> rooms, RegistryKey<StructurePool> corridors, RegistryKey<StructurePool> onward, int radius, int minRooms, int maxRooms) {
    }

    private static final List<Level> LEVELS = List.of(
            new Level(pool("l1_rooms"), pool("l1_corridors"), pool("l1_down"), 60, 8, 14),
            new Level(pool("l2_rooms"), pool("l2_corridors"), pool("l2_down"), 68, 8, 14),
            new Level(pool("l3_rooms"), pool("l3_corridors"), pool("vault"), 76, 8, 14));

    private record Variant(List<StructureTemplate.JigsawBlockInfo> jigsaws, BlockBox box) {
    }

    private record Open(PoolStructurePiece piece, StructureTemplate.JigsawBlockInfo jigsaw) {
        BlockPos pos() {
            return jigsaw.info().pos();
        }

        Direction facing() {
            return JigsawBlock.getFacing(jigsaw.info().state());
        }
    }

    private final StructureTemplateManager manager;
    private final Registry<StructurePool> pools;
    private final HeightLimitView heights;
    private final Random random;
    private final BlockPos center;
    private final List<BlockBox> boxes = new ArrayList<>();
    private final Map<StructurePoolElement, Variant[]> variants = new IdentityHashMap<>();
    private final List<List<PoolStructurePiece>> byLevel = new ArrayList<>();

    private HimringAssembler(Structure.Context context, Random random, BlockPos center) {
        this.manager = context.structureTemplateManager();
        this.pools = context.dynamicRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        this.heights = context.world();
        this.random = random;
        this.center = center;
    }

    private static RegistryKey<StructurePool> pool(String name) {
        return RegistryKey.of(RegistryKeys.TEMPLATE_POOL, MiddleEarth.id("himring/" + name));
    }

    // the pieces, the core first; empty when the core's template is missing
    static List<StructurePiece> assemble(Structure.Context context, Random random, BlockPos center, BlockRotation rotation) {
        return new HimringAssembler(context, random, center).run(rotation);
    }

    private List<StructurePiece> run(BlockRotation rotation) {
        List<StructurePiece> pieces = new ArrayList<>();
        PoolStructurePiece core = core(rotation);
        if (core == null) return pieces;
        pieces.add(core);
        List<Open> entrances = new ArrayList<>();
        List<Open> plots = new ArrayList<>();
        for (StructureTemplate.JigsawBlockInfo jigsaw : jigsaws(core)) {
            if (jigsaw.pool().equals(OUTBUILDINGS)) plots.add(new Open(core, jigsaw));
            else if (JigsawBlock.getFacing(jigsaw.info().state()) == Direction.DOWN) entrances.add(new Open(core, jigsaw));
        }
        outbuildings(plots, pieces);
        // the keep's stair, then whatever its foot leads into; the well shaft first, so the levels are laid round it
        List<Open> seeds = new ArrayList<>();
        for (Open entrance : entrances) {
            PoolStructurePiece shaft = attach(entrance, entrance.jigsaw().pool(), box -> true, null);
            if (shaft == null) {
                MiddleEarth.LOGGER.logError("Himring: nothing fits under " + entrance.jigsaw().pool().getValue());
                continue;
            }
            pieces.add(shaft);
            for (Open door : doors(shaft, entrance)) seeds.addAll(lead(door, pieces));
        }
        for (Level level : LEVELS) {
            seeds = level(level, seeds, pieces);
            if (seeds.isEmpty()) break;
        }
        if (byLevel.size() == LEVELS.size()) breakthroughs(byLevel.get(1), byLevel.get(2), pieces);
        return pieces;
    }

    private PoolStructurePiece core(BlockRotation rotation) {
        Optional<RegistryEntry.Reference<StructurePool>> pool = pools.getOptional(CORE);
        if (pool.isEmpty()) return null;
        StructurePoolElement element = pool.get().value().getRandomElement(random);
        if (element == EmptyPoolElement.INSTANCE) return null;
        Variant variant = variant(element, rotation);
        for (StructureTemplate.JigsawBlockInfo jigsaw : variant.jigsaws()) {
            if (!CENTER.equals(jigsaw.name())) continue;
            BlockPos origin = center.subtract(jigsaw.info().pos());
            return piece(element, origin, rotation, variant.box().offset(origin.getX(), origin.getY(), origin.getZ()));
        }
        MiddleEarth.LOGGER.logError("Himring core template has no centre jigsaw");
        return null;
    }

    // each plot takes the first outbuilding (in random order) not used yet that fits it
    private void outbuildings(List<Open> plots, List<StructurePiece> pieces) {
        Optional<RegistryEntry.Reference<StructurePool>> pool = pools.getOptional(OUTBUILDINGS);
        if (pool.isEmpty()) return;
        List<StructurePoolElement> unused = new ArrayList<>(new LinkedHashSet<>(pool.get().value().getElementIndicesInRandomOrder(random)));
        List<BlockBox> buildings = new ArrayList<>();
        for (Open plot : shuffled(plots)) {
            for (StructurePoolElement element : unused) {
                PoolStructurePiece building = fitTo(plot, element, box -> buildings.stream().noneMatch(box::intersects));
                if (building == null) continue;
                buildings.add(building.getBoundingBox());
                pieces.add(building);
                unused.remove(element);
                break;
            }
        }
    }

    // a seed door's own pool, when it isn't a level's, is a room that must come first (the cistern under the well)
    private List<Open> lead(Open door, List<StructurePiece> pieces) {
        boolean levelPool = LEVELS.stream().anyMatch(level -> level.rooms().equals(door.jigsaw().pool()) || level.corridors().equals(door.jigsaw().pool()));
        if (levelPool) return List.of(door);
        PoolStructurePiece first = attach(door, door.jigsaw().pool(), box -> fitsLevel(box, LEVELS.get(0)), null);
        if (first == null) return List.of();
        pieces.add(first);
        return doors(first, door);
    }

    // grows one level from its seed doors; returns the doors of the way on that lead down, empty when there is none
    private List<Open> level(Level level, List<Open> seeds, List<StructurePiece> pieces) {
        for (int attempt = 0; attempt < LEVEL_TRIES; attempt++) {
            List<PoolStructurePiece> laid = new ArrayList<>();
            List<Open> open = new ArrayList<>(seeds);
            List<Open> dead = new ArrayList<>();
            Map<StructurePoolElement, Integer> used = new HashMap<>();
            int target = level.minRooms() + random.nextInt(level.maxRooms() - level.minRooms() + 1);
            int rooms = 0;
            while (!open.isEmpty() && rooms < target && laid.size() < MAX_PIECES) {
                Open door = open.remove(random.nextInt(open.size()));
                boolean roomFirst = random.nextFloat() < ROOM_CHANCE;
                PoolStructurePiece piece = null;
                for (int pick = 0; pick < 2 && piece == null; pick++) {
                    boolean room = roomFirst == (pick == 0);
                    piece = attach(door, room ? level.rooms() : level.corridors(), box -> fitsLevel(box, level), room ? used : null);
                    if (piece != null && room) rooms++;
                }
                if (piece == null) {
                    dead.add(door);
                    continue;
                }
                laid.add(piece);
                open.addAll(doors(piece, door));
            }
            open.addAll(dead);
            BlockPos entry = seeds.isEmpty() ? center : seeds.get(0).pos();
            PoolStructurePiece onward = null;
            Open taken = null;
            List<Open> far = new ArrayList<>(open);
            far.sort(Comparator.comparingDouble((Open o) -> -o.pos().getSquaredDistance(entry)));
            for (int i = 0; i < far.size() && onward == null; i++) {
                onward = attach(far.get(i), level.onward(), box -> fitsOnward(box, level), null);
                if (onward != null) taken = far.get(i);
            }
            if (onward == null && attempt < LEVEL_TRIES - 1) {
                for (PoolStructurePiece piece : laid) boxes.remove(piece.getBoundingBox());
                continue;
            }
            if (taken != null) {
                open.remove(taken);
                laid.add(onward);
            }
            close(open, laid);
            pieces.addAll(laid);
            byLevel.add(laid);
            if (onward == null) {
                MiddleEarth.LOGGER.logError("Himring: no way on from level " + (LEVELS.indexOf(level) + 1) + " after " + LEVEL_TRIES + " tries");
                return List.of();
            }
            int top = taken.pos().getY();
            List<Open> below = new ArrayList<>();
            for (Open door : doors(onward, taken)) if (door.pos().getY() < top) below.add(door);
            return below;
        }
        return List.of();
    }

    // a few Catacombs pieces over Drowned Deep ones, chosen at random, each offered the chance to rot through
    private void breakthroughs(List<PoolStructurePiece> upper, List<PoolStructurePiece> lower, List<StructurePiece> pieces) {
        int made = 0;
        for (PoolStructurePiece top : shuffled(upper)) {
            BlockBox a = top.getBoundingBox();
            for (PoolStructurePiece bottom : shuffled(lower)) {
                BlockBox b = bottom.getBoundingBox();
                if (b.getMaxY() >= a.getMinY()) continue;
                int x0 = Math.max(a.getMinX(), b.getMinX()) + 1, x1 = Math.min(a.getMaxX(), b.getMaxX()) - 1;
                int z0 = Math.max(a.getMinZ(), b.getMinZ()) + 1, z1 = Math.min(a.getMaxZ(), b.getMaxZ()) - 1;
                if (x1 - x0 + 1 < OVERLAP_MIN || z1 - z0 + 1 < OVERLAP_MIN) continue;
                pieces.add(new HimringBreakthroughPiece(new BlockBox(x0, b.getMinY(), z0, x1, a.getMaxY(), z1), a.getMinY()));
                if (++made >= BREAKTHROUGHS) return;
                break;
            }
        }
    }

    // open doors facing each other stay open; the rest get a rubble cap where one fits
    private void close(List<Open> open, List<PoolStructurePiece> laid) {
        List<Open> left = new ArrayList<>(open);
        for (Open door : open) {
            if (!left.contains(door)) continue;
            BlockPos front = door.pos().offset(door.facing());
            Open partner = left.stream().filter(o -> o != door && o.pos().equals(front) && o.facing() == door.facing().getOpposite()).findFirst().orElse(null);
            if (partner != null) {
                left.remove(door);
                left.remove(partner);
            }
        }
        for (Open door : left) {
            PoolStructurePiece cap = attach(door, CAPS, box -> true, null);
            if (cap != null) laid.add(cap);
        }
    }

    // the first element of the pool, in random weighted order, that attaches to door and passes test
    private PoolStructurePiece attach(Open door, RegistryKey<StructurePool> key, java.util.function.Predicate<BlockBox> test, Map<StructurePoolElement, Integer> used) {
        Optional<RegistryEntry.Reference<StructurePool>> pool = pools.getOptional(key);
        if (pool.isEmpty()) return null;
        for (StructurePoolElement element : new LinkedHashSet<>(pool.get().value().getElementIndicesInRandomOrder(random))) {
            if (element == EmptyPoolElement.INSTANCE) continue;
            if (used != null && used.getOrDefault(element, 0) >= SAME_ROOM_MAX) continue;
            PoolStructurePiece piece = fitTo(door, element, test);
            if (piece == null) continue;
            if (used != null) used.merge(element, 1, Integer::sum);
            return piece;
        }
        return null;
    }

    private PoolStructurePiece fitTo(Open door, StructurePoolElement element, java.util.function.Predicate<BlockBox> test) {
        BlockPos front = door.pos().offset(door.facing());
        for (BlockRotation rotation : BlockRotation.randomRotationOrder(random)) {
            Variant variant = variant(element, rotation);
            for (StructureTemplate.JigsawBlockInfo other : variant.jigsaws()) {
                if (!JigsawBlock.attachmentMatches(door.jigsaw(), other)) continue;
                BlockPos origin = front.subtract(other.info().pos());
                BlockBox box = variant.box().offset(origin.getX(), origin.getY(), origin.getZ());
                if (boxes.stream().anyMatch(box::intersects) || !test.test(box)) continue;
                PoolStructurePiece piece = piece(element, origin, rotation, box);
                boxes.add(box);
                return piece;
            }
        }
        return null;
    }

    private boolean fitsLevel(BlockBox box, Level level) {
        return within(box, level.radius()) && underground(box);
    }

    // the way on sets out from the level's outermost doors, so it may run a stairwell's length past the level's edge
    private boolean fitsOnward(BlockBox box, Level level) {
        return within(box, level.radius() + ONWARD_REACH) && box.getMinY() > heights.getBottomY() + 4 && underground(box);
    }

    private boolean within(BlockBox box, int radius) {
        return Math.max(Math.max(Math.abs(box.getMinX() - center.getX()), Math.abs(box.getMaxX() - center.getX())),
                Math.max(Math.abs(box.getMinZ() - center.getZ()), Math.abs(box.getMaxZ() - center.getZ()))) <= radius;
    }

    // out past the walls the hill falls away, so the rock over a piece is checked at its corners and middle
    private boolean underground(BlockBox box) {
        if (box.getMinY() <= heights.getBottomY() + 2) return false;
        int[][] spots = {{box.getMinX(), box.getMinZ()}, {box.getMaxX(), box.getMinZ()}, {box.getMinX(), box.getMaxZ()}, {box.getMaxX(), box.getMaxZ()},
                {box.getCenter().getX(), box.getCenter().getZ()}};
        for (int[] spot : spots) {
            if (HimringFortressPiece.oct(spot[0] - center.getX(), spot[1] - center.getZ()) <= HimringFortressPiece.OUTER_WALL) continue;
            if (RuinKit.terrainTop(spot[0], spot[1]) < box.getMaxY() + WALL_CLEARANCE) return false;
        }
        return true;
    }

    // the piece's door jigsaws, absolute, except the one it was attached by
    private List<Open> doors(PoolStructurePiece piece, Open by) {
        BlockPos joined = by.pos().offset(by.facing());
        List<Open> doors = new ArrayList<>();
        for (StructureTemplate.JigsawBlockInfo jigsaw : jigsaws(piece)) {
            if (!(DOOR.equals(jigsaw.name()) || FOOT.equals(jigsaw.name())) || jigsaw.info().pos().equals(joined)) continue;
            doors.add(new Open(piece, jigsaw));
        }
        return doors;
    }

    private List<StructureTemplate.JigsawBlockInfo> jigsaws(PoolStructurePiece piece) {
        return piece.getPoolElement().getStructureBlockInfos(manager, piece.getPos(), piece.getRotation(), random);
    }

    private Variant variant(StructurePoolElement element, BlockRotation rotation) {
        Variant[] all = variants.computeIfAbsent(element, key -> new Variant[BlockRotation.values().length]);
        Variant variant = all[rotation.ordinal()];
        if (variant == null) {
            variant = new Variant(element.getStructureBlockInfos(manager, BlockPos.ORIGIN, rotation, random), element.getBoundingBox(manager, BlockPos.ORIGIN, rotation));
            all[rotation.ordinal()] = variant;
        }
        return variant;
    }

    private PoolStructurePiece piece(StructurePoolElement element, BlockPos origin, BlockRotation rotation, BlockBox box) {
        return new PoolStructurePiece(manager, element, origin, element.getGroundLevelDelta(), rotation, box, LIQUIDS);
    }

    private <T> List<T> shuffled(List<T> list) {
        List<T> copy = new ArrayList<>(list);
        for (int i = copy.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            T t = copy.get(i);
            copy.set(i, copy.get(j));
            copy.set(j, t);
        }
        return copy;
    }
}

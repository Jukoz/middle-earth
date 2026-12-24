package net.sevenstars.middleearth.features.generation.gen.structure;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.SynchronousResourceReloader;
import net.minecraft.structure.JigsawJunction;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.pool.SinglePoolElement;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.caves.LongbeardMine;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntBinaryOperator;

/**
 * Sets surface buildings down on the ground they stand on. Each template has a ground row, the row that belongs at the
 * natural surface: row 0 unless data/middle-earth/structure_ground.json says otherwise. After a structure is planned,
 * its rigid pieces are grouped into buildings (rigid pieces that touch move together), and each building is moved to
 * the median ground under it. A building joined to a terrain-following street moves at most MAX_DOOR_STEP, because
 * the jigsaw already put its door at the street's height. A free-standing one moves at most MAX_FREE_MOVE.
 */
public final class StructureGround implements ModInitializer {
    private static final String FILE = "structure_ground.json";
    public static final int MAX_DOOR_STEP = 2;
    public static final int MAX_FREE_MOVE = 6;
    private static final int SAMPLE_STEP = 2;
    // a piece whose ground row is this far over the ground under it is held up on purpose (stilts, a tree, a bridge)
    private static final int RAISED = 8;
    // a piece whose top lies this far under the ground is underground (a hold's halls, a burrow) and doesn't sit on it;
    // it still moves with the building it touches, so its corridors stay joined
    private static final int BURIED = 4;
    /** dev switch for the structure survey; on by default */
    public static volatile boolean settleBuildings = !Boolean.getBoolean("me.noSettle");

    private static volatile Map<Identifier, Integer> rows = Map.of();

    @Override
    public void onInitialize() {
        ResourceLoader.get(ResourceType.SERVER_DATA).registerReloader(MiddleEarth.id("structure_ground"),
                (SynchronousResourceReloader) StructureGround::load);
    }

    private static void load(ResourceManager manager) {
        Map<Identifier, Integer> loaded = new HashMap<>();
        for (Resource file : manager.getAllResources(MiddleEarth.id(FILE))) {
            try (Reader reader = file.getReader()) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (!parsed.isJsonObject() || !parsed.getAsJsonObject().has("ground_rows")) continue;
                JsonObject entries = parsed.getAsJsonObject().getAsJsonObject("ground_rows");
                for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
                    Identifier id = Identifier.tryParse(entry.getKey());
                    if (id != null) loaded.put(id, entry.getValue().getAsInt());
                }
            } catch (Exception exception) {
                MiddleEarth.LOGGER.logWarn("Couldn't read structure ground rows from " + file.getPackId() + ": " + exception);
            }
        }
        rows = Map.copyOf(loaded);
    }

    /** the template row that belongs at ground level */
    public static int groundRow(PoolStructurePiece piece) {
        if (piece.getPoolElement() instanceof SinglePoolElement single) {
            Optional<Identifier> id = single.location.left();
            if (id.isPresent()) return rows.getOrDefault(id.get(), 0);
        }
        return 0;
    }

    /** the world y of the piece's ground row */
    public static int groundY(PoolStructurePiece piece) {
        return piece.getBoundingBox().getMinY() + groundRow(piece);
    }

    private static boolean rigid(StructurePiece piece) {
        return piece instanceof PoolStructurePiece pool && pool.getPoolElement().getProjection() == StructurePool.Projection.RIGID
                && !LongbeardMine.isMineElement(pool.getPoolElement());
    }

    /** the top ground block (not water) */
    public static int groundTop(Structure.Context context, int x, int z) {
        return context.chunkGenerator().getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, context.world(), context.noiseConfig()) - 1;
    }

    /** a building: rigid pieces that touch, and whether one of them joins a terrain-following piece */
    public static final class Building {
        final List<PoolStructurePiece> pieces = new ArrayList<>();
        boolean onStreet;

        public List<PoolStructurePiece> pieces() {
            return pieces;
        }

        public boolean onStreet() {
            return onStreet;
        }
    }

    /** Moves each building of a planned structure onto the median ground under it. */
    public static void settle(Structure.Context context, List<StructurePiece> pieces) {
        if (!settleBuildings) return;
        IntBinaryOperator ground = (x, z) -> groundTop(context, x, z);
        for (Building building : buildings(pieces)) {
            int move = move(ground, building);
            if (move != 0) for (PoolStructurePiece piece : building.pieces) piece.translate(0, move, 0);
        }
    }

    /** how far a building should move to sit on its ground, already capped */
    public static int move(IntBinaryOperator ground, Building building) {
        int median = medianOffset(ground, building);
        int cap = building.onStreet ? MAX_DOOR_STEP : MAX_FREE_MOVE;
        return median == Integer.MIN_VALUE ? 0 : MathHelper.clamp(median, -cap, cap);
    }

    /**
     * the median height of the ground over the building's ground row, counting only the pieces that sit on the ground;
     * MIN_VALUE when none do (it stands raised on purpose, or is all underground)
     */
    public static int medianOffset(IntBinaryOperator groundTop, Building building) {
        int[] offsets = new int[64];
        int count = 0;
        for (PoolStructurePiece piece : building.pieces) {
            BlockBox box = piece.getBoundingBox();
            int ground = groundY(piece);
            int raised = 0, buried = 0, seen = 0;
            int start = count;
            for (int x = box.getMinX(); x <= box.getMaxX(); x += SAMPLE_STEP) {
                for (int z = box.getMinZ(); z <= box.getMaxZ(); z += SAMPLE_STEP) {
                    int top = groundTop.applyAsInt(x, z);
                    int offset = top - ground;
                    if (offset < -RAISED) raised++;
                    if (top - box.getMaxY() > BURIED) buried++;
                    seen++;
                    if (count == offsets.length) offsets = Arrays.copyOf(offsets, count * 2);
                    offsets[count++] = offset;
                }
            }
            // a piece held well over the ground on purpose, or buried under it, isn't what sets the building down
            if (raised * 2 > seen || buried * 2 > seen) count = start;
        }
        if (count == 0) return Integer.MIN_VALUE;
        Arrays.sort(offsets, 0, count);
        return offsets[count / 2];
    }

    /** groups the rigid pieces into buildings: pieces whose boxes touch belong together */
    public static List<Building> buildings(List<StructurePiece> pieces) {
        List<PoolStructurePiece> rigid = new ArrayList<>();
        List<BlockBox> following = new ArrayList<>();
        for (StructurePiece piece : pieces) {
            if (rigid(piece)) rigid.add((PoolStructurePiece) piece);
            else if (piece instanceof PoolStructurePiece pool && pool.getPoolElement().getProjection() == StructurePool.Projection.TERRAIN_MATCHING)
                following.add(piece.getBoundingBox());
        }
        int[] parent = new int[rigid.size()];
        for (int i = 0; i < parent.length; i++) parent[i] = i;
        for (int i = 0; i < rigid.size(); i++) {
            BlockBox a = rigid.get(i).getBoundingBox().expand(1);
            for (int j = i + 1; j < rigid.size(); j++) {
                if (a.intersects(rigid.get(j).getBoundingBox())) union(parent, i, j);
            }
        }
        Map<Integer, Building> byRoot = new HashMap<>();
        for (int i = 0; i < rigid.size(); i++) {
            PoolStructurePiece piece = rigid.get(i);
            Building building = byRoot.computeIfAbsent(find(parent, i), root -> new Building());
            building.pieces.add(piece);
            if (!building.onStreet && joinsStreet(piece, following)) building.onStreet = true;
        }
        return new ArrayList<>(byRoot.values());
    }

    private static boolean joinsStreet(PoolStructurePiece piece, List<BlockBox> following) {
        for (JigsawJunction junction : piece.getJunctions()) {
            if (junction.getDestProjection() == StructurePool.Projection.TERRAIN_MATCHING) return true;
        }
        BlockBox grown = piece.getBoundingBox().expand(1);
        for (BlockBox street : following) {
            if (grown.getMinX() <= street.getMaxX() && grown.getMaxX() >= street.getMinX()
                    && grown.getMinZ() <= street.getMaxZ() && grown.getMaxZ() >= street.getMinZ()) return true;
        }
        return false;
    }

    private static int find(int[] parent, int i) {
        while (parent[i] != i) {
            parent[i] = parent[parent[i]];
            i = parent[i];
        }
        return i;
    }

    private static void union(int[] parent, int a, int b) {
        parent[find(parent, a)] = find(parent, b);
    }
}

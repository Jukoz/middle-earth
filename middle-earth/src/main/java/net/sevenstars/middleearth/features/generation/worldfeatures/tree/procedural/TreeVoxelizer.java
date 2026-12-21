package net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.SlabType;
import net.minecraft.block.enums.WallShape;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.TestableWorld;
import net.minecraft.world.gen.feature.TreeFeature;
import net.sevenstars.middleearth.features.building.block.verticalSlabs.VerticalSlabBlock;
import net.sevenstars.middleearth.features.building.sets.BlockRecordTypes;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.BranchBlock;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * Turns skeleton segments into blocks. Thick segments are tubes: a cell is wood when its centre lies within
 * the radius of the segment itself (not of an axis-aligned disc, and with no rounding slack), so diagonals and
 * joints are only as thick as the branch. Wide tubes get a rim of slabs / vertical slabs. Thin segments are a
 * one-block path stepping one axis at a time, as logs, boughs or branches by radius (walls and fences for a
 * set without them); branch arms follow the path's own steps, so side-by-side runs don't fuse; a log path climbing or
 * dropping diagonally gets a stair at each elbow. Every shaped piece carries the tree_part flag.
 * Where two pieces want the same cell the thicker kind wins.
 */
public final class TreeVoxelizer {
    public static final int FENCE = 1, WALL = 2, SHAPED = 3, LOG = 4;
    // below THICK a segment is a 1-wide path: a thin tube would fill 1 cell when centred on a block but 2x2 when its
    // axis drifts onto a block edge, so a gently bending trunk would seem to swell
    private static final double THICK = 1.0, LOG_PATH = 0.45, WALL_PATH = 0.22;
    private static final double RIM_START = 1.2, RIM_WIDTH = 0.45;

    public record Piece(int rank, BlockState state) {
    }

    private final Long2ObjectLinkedOpenHashMap<Piece> pieces = new Long2ObjectLinkedOpenHashMap<>();
    // per cell, a bit per direction the path stepped through (Direction ids), for branch arms
    private final Long2IntOpenHashMap links = new Long2IntOpenHashMap();
    private final BlockState log;
    // dead and damaged trees show the cut rings where a log ends; living ones are bark all over
    private boolean barkEnds;
    @Nullable
    private final BlockRecordTypes.WoodSet set;

    public TreeVoxelizer barkEnds(boolean barkEnds) {
        this.barkEnds = barkEnds;
        return this;
    }

    public TreeVoxelizer(BlockState log, @Nullable BlockRecordTypes.WoodSet set) {
        this.log = log;
        this.set = set;
    }

    public void segment(Vec3d a, Vec3d b, double r) {
        Direction.Axis axis = dominantAxis(b.subtract(a));
        Piece logPiece = new Piece(LOG, withAxis(axis));
        if (r >= THICK) {
            tube(a, b, r, logPiece);
            walk(a, b, logPiece, false); // the centre line keeps a narrow tube face-connected
            return;
        }
        Piece piece = thinPiece(r, logPiece);
        walk(a, b, piece, piece.rank == LOG);
    }

    // A single tree-part piece placed directly (roots, collars); ignored when the set lacks it
    public void put(BlockPos pos, @Nullable Piece piece) {
        if (piece == null) return;
        long key = pos.asLong();
        Piece old = pieces.get(key);
        if (old == null || old.rank < piece.rank) pieces.put(key, piece);
    }

    private void link(BlockPos from, Direction step) {
        links.put(from.asLong(), links.get(from.asLong()) | 1 << step.getIndex());
        long to = from.offset(step).asLong();
        links.put(to, links.get(to) | 1 << step.getOpposite().getIndex());
    }

    public boolean has(BlockPos pos) {
        return pieces.containsKey(pos.asLong());
    }

    private void tube(Vec3d a, Vec3d b, double r, Piece logPiece) {
        boolean rim = set != null && r >= RIM_START;
        double pad = rim ? r + RIM_WIDTH : r;
        int x0 = MathHelper.floor(Math.min(a.x, b.x) - pad), x1 = MathHelper.floor(Math.max(a.x, b.x) + pad);
        int y0 = MathHelper.floor(Math.min(a.y, b.y) - pad), y1 = MathHelper.floor(Math.max(a.y, b.y) + pad);
        int z0 = MathHelper.floor(Math.min(a.z, b.z) - pad), z1 = MathHelper.floor(Math.max(a.z, b.z) + pad);
        Vec3d ab = b.subtract(a);
        double lengthSq = Math.max(1e-6, ab.lengthSquared());
        BlockPos.Mutable cell = new BlockPos.Mutable();
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    Vec3d centre = new Vec3d(x + 0.5, y + 0.5, z + 0.5);
                    double t = MathHelper.clamp(centre.subtract(a).dotProduct(ab) / lengthSq, 0, 1);
                    Vec3d outward = centre.subtract(a.add(ab.multiply(t)));
                    double distance = outward.length();
                    cell.set(x, y, z);
                    if (distance <= r) put(cell, logPiece);
                    else if (rim && distance <= r + RIM_WIDTH) put(cell, rimPiece(outward));
                }
            }
        }
    }

    private void walk(Vec3d a, Vec3d b, Piece piece, boolean stairs) {
        int steps = Math.max(1, (int) Math.ceil(a.distanceTo(b) * 3));
        BlockPos last = null;
        for (int s = 0; s <= steps; s++) {
            BlockPos cell = BlockPos.ofFloored(a.lerp(b, (double) s / steps));
            if (last == null) put(cell, piece);
            else if (!cell.equals(last)) stepTo(last, cell, piece, stairs);
            last = cell;
        }
    }

    private void stepTo(BlockPos from, BlockPos to, Piece piece, boolean stairs) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), dz = to.getZ() - from.getZ();
        if (stairs && Math.abs(dy) == 1 && Math.abs(dx) + Math.abs(dz) == 1) {
            // the elbow above (or below) the last cell: its low half rests on that cell, its high back meets the next
            Piece stair = stairPiece(Direction.getFacing(dx, 0, dz), dy > 0 ? BlockHalf.BOTTOM : BlockHalf.TOP);
            if (stair != null) {
                put(from.up(dy), stair);
                put(to, piece);
                return;
            }
        }
        BlockPos.Mutable walk = from.mutableCopy();
        while (!walk.equals(to)) {
            Direction step;
            if (walk.getY() != to.getY()) step = to.getY() > walk.getY() ? Direction.UP : Direction.DOWN;
            else if (walk.getX() != to.getX()) step = to.getX() > walk.getX() ? Direction.EAST : Direction.WEST;
            else step = to.getZ() > walk.getZ() ? Direction.SOUTH : Direction.NORTH;
            link(walk, step);
            walk.move(step);
            put(walk, piece);
        }
    }

    private Piece thinPiece(double r, Piece logPiece) {
        if (r >= LOG_PATH) return logPiece;
        if (r >= WALL_PATH) {
            Piece bough = flagged(set == null || set.bough() == null ? null : set.bough().getDefaultState(), WALL);
            if (bough != null) return bough;
            Piece wall = flagged(set == null ? null : set.wall().getDefaultState(), WALL);
            if (wall != null) return wall;
        }
        Piece branch = flagged(set == null || set.branch() == null ? null : set.branch().getDefaultState(), FENCE);
        if (branch != null) return branch;
        Piece fence = flagged(set == null ? null : set.fence().getDefaultState(), FENCE);
        return fence != null ? fence : logPiece;
    }

    @Nullable
    public Piece rimPiece(Vec3d outward) {
        if (set == null) return null;
        if (Math.abs(outward.y) > Math.max(Math.abs(outward.x), Math.abs(outward.z))) {
            BlockState slab = set.slab().getDefaultState();
            return slab.contains(SlabBlock.TYPE) ? flagged(slab.with(SlabBlock.TYPE, outward.y > 0 ? SlabType.BOTTOM : SlabType.TOP), SHAPED) : null;
        }
        // a vertical slab's solid half is on the side opposite its facing
        BlockState slab = set.verticalSlab().getDefaultState();
        return slab.contains(VerticalSlabBlock.FACING)
                ? flagged(slab.with(VerticalSlabBlock.FACING, Direction.getFacing(outward.x, 0, outward.z)), SHAPED) : null;
    }

    // A stair's full-height back is on its facing side; BOTTOM sits on what is below, TOP hangs from what is above
    @Nullable
    public Piece stairPiece(Direction facing, BlockHalf half) {
        if (set == null) return null;
        BlockState stairs = set.stairs().getDefaultState();
        if (!stairs.contains(StairsBlock.FACING)) return null;
        return flagged(stairs.with(StairsBlock.FACING, facing).with(StairsBlock.HALF, half), SHAPED);
    }

    @Nullable
    public Piece slabPiece(SlabType type) {
        if (set == null) return null;
        BlockState slab = set.slab().getDefaultState();
        return slab.contains(SlabBlock.TYPE) ? flagged(slab.with(SlabBlock.TYPE, type), SHAPED) : null;
    }

    public Piece logPiece(Direction.Axis axis) {
        return new Piece(LOG, withAxis(axis));
    }

    @Nullable
    private static Piece flagged(@Nullable BlockState state, int rank) {
        if (state == null || !state.contains(TreeParts.TREE_PART)) return null;
        return new Piece(rank, state.with(TreeParts.TREE_PART, true));
    }

    // Between these layers (inclusive) keep only the plus of five cells around the foot's column, trimming any rounded
    // tube end that bulges into a structure's clear band
    public void clipToCore(BlockPos foot, int fromY, int toY) {
        pieces.keySet().removeIf((long key) -> {
            int y = BlockPos.unpackLongY(key) - foot.getY();
            int dx = BlockPos.unpackLongX(key) - foot.getX(), dz = BlockPos.unpackLongZ(key) - foot.getZ();
            return y >= fromY && y <= toY && Math.abs(dx) + Math.abs(dz) > 1;
        });
    }

    public void place(TestableWorld world, BiConsumer<BlockPos, BlockState> replacer) {
        connectThinPieces(world);
        if (barkEnds) coverLogEnds(world);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (Long2ObjectLinkedOpenHashMap.Entry<Piece> entry : pieces.long2ObjectEntrySet()) {
            pos.set(entry.getLongKey());
            if (TreeFeature.canReplace(world, pos) || world.testBlockState(pos, TreeParts::isTreeWood)) {
                replacer.accept(pos.toImmutable(), entry.getValue().state);
            }
        }
    }

    // A log whose end would show (a tip, an elbow, the top of a limb) becomes the bark-on-all-sides wood block.
    // An end resting on solid ground counts as covered, since the ground hides it.
    private void coverLogEnds(TestableWorld world) {
        if (set == null) return;
        Block logBlock = log.getBlock();
        for (Long2ObjectLinkedOpenHashMap.Entry<Piece> entry : pieces.long2ObjectEntrySet()) {
            BlockState state = entry.getValue().state;
            if (!state.isOf(logBlock) || !state.contains(PillarBlock.AXIS)) continue;
            BlockPos pos = BlockPos.fromLong(entry.getLongKey());
            Direction.Axis axis = state.get(PillarBlock.AXIS);
            boolean covered = true;
            for (Direction end : new Direction[]{Direction.from(axis, Direction.AxisDirection.POSITIVE), Direction.from(axis, Direction.AxisDirection.NEGATIVE)}) {
                if (end == Direction.DOWN && onGround(world, pos)) continue;
                // only a full log hides the end; a slab, stair or branch beside it leaves the rings showing
                Piece next = pieces.get(pos.offset(end).asLong());
                if (next == null || next.rank != LOG) covered = false;
            }
            if (!covered && set.wood().getDefaultState().contains(PillarBlock.AXIS)) {
                entry.setValue(new Piece(entry.getValue().rank, set.wood().getDefaultState().with(PillarBlock.AXIS, axis)));
            }
        }
    }

    // Solid ground (not this tree, not leaves or plants) right under this cell
    private boolean onGround(TestableWorld world, BlockPos pos) {
        BlockPos below = pos.down();
        return !pieces.containsKey(below.asLong()) && world.testBlockState(below, s -> s.blocksMovement() && !(s.getBlock() instanceof net.minecraft.block.LeavesBlock) && !TreeParts.isTreeWood(s));
    }

    // Worldgen sends no neighbour updates, so branch, fence and wall arms are set here from the finished layout
    private void connectThinPieces(TestableWorld world) {
        for (Long2ObjectLinkedOpenHashMap.Entry<Piece> entry : pieces.long2ObjectEntrySet()) {
            BlockState state = entry.getValue().state;
            if (state.getBlock() instanceof BranchBlock) {
                long key = entry.getLongKey();
                int mask = links.get(key);
                BlockPos pos = BlockPos.fromLong(key);
                int arms = 0;
                boolean upright = false;
                for (Direction side : Direction.values()) {
                    boolean joined = (mask >> side.getIndex() & 1) != 0 && pieces.containsKey(pos.offset(side).asLong());
                    state = state.with(BranchBlock.FACING_PROPERTIES.get(side), joined);
                    if (joined) arms++;
                    if (joined && side.getAxis() == Direction.Axis.Y) upright = true;
                }
                // on the ground: an upright piece and a root's tip always reach down to it, a piece lying along it only now and then
                if (onGround(world, pos) && (upright || arms <= 1 || Math.floorMod(MathHelper.hashCode(pos.getX(), pos.getY(), pos.getZ()), 5) == 0)) {
                    state = state.with(BranchBlock.DOWN, true);
                }
                entry.setValue(new Piece(entry.getValue().rank, state));
                continue;
            }
            boolean fence = state.getBlock() instanceof FenceBlock;
            boolean wall = state.getBlock() instanceof WallBlock;
            if (!fence && !wall) continue;
            BlockPos pos = BlockPos.fromLong(entry.getLongKey());
            for (Direction side : Direction.Type.HORIZONTAL) {
                boolean joined = pieces.containsKey(pos.offset(side).asLong());
                if (fence) state = state.with(fenceSide(side), joined);
                else state = state.with(wallSide(side), joined ? WallShape.LOW : WallShape.NONE);
            }
            if (wall) state = state.with(WallBlock.UP, true);
            entry.setValue(new Piece(entry.getValue().rank, state));
        }
    }

    private static BooleanProperty fenceSide(Direction side) {
        return switch (side) {
            case NORTH -> FenceBlock.NORTH;
            case SOUTH -> FenceBlock.SOUTH;
            case EAST -> FenceBlock.EAST;
            default -> FenceBlock.WEST;
        };
    }

    private static EnumProperty<WallShape> wallSide(Direction side) {
        return switch (side) {
            case NORTH -> WallBlock.NORTH_WALL_SHAPE;
            case SOUTH -> WallBlock.SOUTH_WALL_SHAPE;
            case EAST -> WallBlock.EAST_WALL_SHAPE;
            default -> WallBlock.WEST_WALL_SHAPE;
        };
    }

    private BlockState withAxis(Direction.Axis axis) {
        return log.contains(PillarBlock.AXIS) ? log.with(PillarBlock.AXIS, axis) : log;
    }

    private static Direction.Axis dominantAxis(Vec3d v) {
        double ax = Math.abs(v.x), ay = Math.abs(v.y), az = Math.abs(v.z);
        // a piece stands upright only when clearly steep, so a climbing limb doesn't show end rings from below
        if (ay >= 1.5 * Math.max(ax, az)) return Direction.Axis.Y;
        return ax >= az ? Direction.Axis.X : Direction.Axis.Z;
    }
}

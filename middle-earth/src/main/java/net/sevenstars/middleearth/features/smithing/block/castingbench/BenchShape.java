package net.sevenstars.middleearth.features.smithing.block.castingbench;

import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Where a Casting Bench sits in its group: alone, one end of a pair (named for the end it is) or one corner of a 2x2
 * square. The sides it is joined on lose their stone rim, and its mould runs a channel across each of them.
 */
public enum BenchShape implements StringIdentifiable {
    SINGLE(),
    PAIR_WEST(Direction.EAST), PAIR_EAST(Direction.WEST), PAIR_NORTH(Direction.SOUTH), PAIR_SOUTH(Direction.NORTH),
    SQUARE_NW(Direction.EAST, Direction.SOUTH), SQUARE_NE(Direction.WEST, Direction.SOUTH),
    SQUARE_SW(Direction.EAST, Direction.NORTH), SQUARE_SE(Direction.WEST, Direction.NORTH);

    private final String name = name().toLowerCase(java.util.Locale.ROOT);
    private final Set<Direction> joined;

    BenchShape(Direction... joined) {
        this.joined = joined.length == 0 ? EnumSet.noneOf(Direction.class) : EnumSet.of(joined[0], joined);
    }

    @Override
    public String asString() {
        return name;
    }

    public boolean joined(Direction side) {
        return joined.contains(side);
    }

    public boolean square() {
        return joined.size() == 2;
    }

    /** Every bench of the group, this one first. */
    public List<BlockPos> members(BlockPos pos) {
        List<BlockPos> out = new ArrayList<>(4);
        out.add(pos);
        for (Direction side : joined) out.add(pos.offset(side));
        if (square()) {
            Direction[] two = joined.toArray(new Direction[0]);
            out.add(pos.offset(two[0]).offset(two[1]));
        }
        return out;
    }

    /** The shape of the bench at {@code at} in the group this one heads from {@code pos}. */
    public BenchShape at(BlockPos pos, BlockPos at) {
        int dx = at.getX() - pos.getX(), dz = at.getZ() - pos.getZ();
        boolean west = joined(Direction.EAST) ? dx == 0 : dx != 0, north = joined(Direction.SOUTH) ? dz == 0 : dz != 0;
        return switch (this) {
            case SINGLE -> SINGLE;
            case PAIR_WEST, PAIR_EAST -> west ? PAIR_WEST : PAIR_EAST;
            case PAIR_NORTH, PAIR_SOUTH -> north ? PAIR_NORTH : PAIR_SOUTH;
            default -> north ? (west ? SQUARE_NW : SQUARE_NE) : (west ? SQUARE_SW : SQUARE_SE);
        };
    }

    /** The square whose north-west corner is {@code nw}, as each corner's shape. */
    public static BenchShape corner(BlockPos nw, BlockPos at) {
        return SQUARE_NW.at(nw, at);
    }

    public static BenchShape pairOf(Direction side) {
        return switch (side) {
            case EAST -> PAIR_WEST;
            case WEST -> PAIR_EAST;
            case SOUTH -> PAIR_NORTH;
            default -> PAIR_SOUTH;
        };
    }
}

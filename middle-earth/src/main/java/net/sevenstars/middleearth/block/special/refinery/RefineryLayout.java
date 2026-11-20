package net.sevenstars.middleearth.block.special.refinery;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.enums.BlockFace;
import net.minecraft.block.enums.SlabType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.special.beamlight.BeamLightBlock;
import net.sevenstars.middleearth.features.building.block.verticalSlabs.VerticalSlabBlock;
import net.sevenstars.middleearth.features.cooking.CookingBlocks;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * The Metallurgic Refinery build, relative to its Hearth. "Front" is the Hearth's facing (towards whoever placed it),
 * "right" is the side the gray pot's mouth opens to. Shared by the server check and the client's ghost preview.
 */
public final class RefineryLayout {
    public enum Kind {
        HEARTH, BASE, BARS, GRAY_POT, HORSESHOE, MOUTH, POUR_LEVER, TOP_SLAB, SIDE_SLAB, CHIMNEY,
        CAULDRON, TABLE, PLATE, BELLOWS
    }

    /** One cell: {@code right}, {@code up} and {@code front} blocks away from the Hearth, plus a key for its place name. */
    public record Part(Kind kind, int right, int up, int front, String where) {
    }

    public static final List<Part> PARTS = List.of(
        part(Kind.HEARTH, 0, 0, 0, "hearth"),
        part(Kind.BASE, -1, 0, -1, "base_back_left"), part(Kind.BASE, 0, 0, -1, "base_back"),
        part(Kind.BASE, 1, 0, -1, "base_back_right"), part(Kind.BASE, -1, 0, 0, "base_left"),
        part(Kind.BASE, 1, 0, 0, "base_right"), part(Kind.BASE, -1, 0, 1, "base_front_left"),
        part(Kind.BASE, 1, 0, 1, "base_front_right"),
        part(Kind.BARS, 0, 0, 1, "bars"),
        part(Kind.GRAY_POT, 0, 1, 0, "pot"),
        part(Kind.HORSESHOE, -1, 1, -1, "wall_back_left"), part(Kind.HORSESHOE, 0, 1, -1, "wall_back"),
        part(Kind.HORSESHOE, -1, 1, 0, "wall_left"), part(Kind.HORSESHOE, -1, 1, 1, "wall_front_left"),
        part(Kind.HORSESHOE, 0, 1, 1, "wall_front"),
        part(Kind.MOUTH, 1, 1, 0, "mouth"),
        part(Kind.POUR_LEVER, 1, 1, 1, "pour_lever"),
        part(Kind.TOP_SLAB, 0, 2, 0, "roof"),
        part(Kind.SIDE_SLAB, -1, 2, -1, "roof_back_left"), part(Kind.SIDE_SLAB, 0, 2, -1, "roof_back"),
        part(Kind.SIDE_SLAB, -1, 2, 0, "roof_left"), part(Kind.SIDE_SLAB, -1, 2, 1, "roof_front_left"),
        part(Kind.SIDE_SLAB, 0, 2, 1, "roof_front"),
        part(Kind.CHIMNEY, 0, 3, 0, "chimney"),
        part(Kind.CAULDRON, 0, 0, -2, "basin"),
        part(Kind.TABLE, 2, 0, 0, "pedestal"),
        part(Kind.PLATE, 2, 1, 0, "mould"),
        part(Kind.BELLOWS, 1, 0, 2, "bellows"));

    /** The base cells that decide the theme. */
    private static final List<Part> BASE = PARTS.stream().filter(p -> p.kind == Kind.BASE).toList();

    private RefineryLayout() {
    }

    private static Part part(Kind kind, int right, int up, int front, String where) {
        return new Part(kind, right, up, front, where);
    }

    public static Direction right(Direction front) {
        return front.rotateYCounterclockwise();
    }

    public static BlockPos at(BlockPos hearth, Direction front, Part part) {
        return hearth.offset(right(front), part.right).up(part.up).offset(front, part.front);
    }

    /** True when every cell of the build is in a loaded chunk, so checking never loads or generates terrain. */
    public static boolean loaded(World world, BlockPos hearth, Direction front) {
        for (Part part : PARTS) {
            if (!world.isPosLoaded(at(hearth, front, part))) {
                return false;
            }
        }
        return true;
    }

    /** The theme with the most base blocks in place, or null when no base block is down yet. */
    public static @Nullable RefineryTheme theme(World world, BlockPos hearth, Direction front) {
        Map<RefineryTheme, Integer> counts = new EnumMap<>(RefineryTheme.class);
        for (Part part : BASE) {
            Block block = world.getBlockState(at(hearth, front, part)).getBlock();
            for (RefineryTheme theme : RefineryTheme.values()) {
                if (block == theme.base()) {
                    counts.merge(theme, 1, Integer::sum);
                }
            }
        }
        RefineryTheme best = null;
        int most = 0;
        for (Map.Entry<RefineryTheme, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > most) {
                best = entry.getKey();
                most = entry.getValue();
            }
        }
        return best;
    }

    /** Cells still wrong, in build order. With no theme yet every theme-stone cell counts as missing. */
    public static List<Part> missing(World world, BlockPos hearth, Direction front, @Nullable RefineryTheme theme) {
        List<Part> missing = new ArrayList<>();
        for (Part part : PARTS) {
            if (part.kind != Kind.HEARTH && !matches(part, world.getBlockState(at(hearth, front, part)), theme, front)) {
                missing.add(part);
            }
        }
        return missing;
    }

    public static boolean matches(Part part, BlockState state, @Nullable RefineryTheme theme, Direction front) {
        return switch (part.kind) {
            case HEARTH -> state.getBlock() instanceof RefineryHearthBlock;
            case BASE, HORSESHOE -> theme != null && state.isOf(theme.base());
            case BARS -> theme != null && state.isOf(theme.bars());
            case GRAY_POT -> state.isOf(DecorativeBlockRegistryME.GRAY_POT);
            case MOUTH -> clear(state);
            case POUR_LEVER -> lever(state, right(front));
            case TOP_SLAB -> theme != null && state.isOf(theme.slab()) && state.get(SlabBlock.TYPE) == SlabType.TOP;
            case SIDE_SLAB -> theme != null && state.isOf(theme.verticalSlab()) && !state.get(VerticalSlabBlock.DOUBLE);
            case CHIMNEY -> state.isOf(DecorativeBlockRegistryME.CHIMNEY);
            case CAULDRON -> state.isOf(Blocks.WATER_CAULDRON);
            case TABLE -> theme != null && state.isOf(theme.table());
            case PLATE -> state.isOf(CookingBlocks.CERAMIC_PLATE);
            case BELLOWS -> state.isOf(SmithingBlocks.BELLOWS);
        };
    }

    /** The mouth counts as clear when empty or only lit by a beam lamp's light block. */
    public static boolean clear(BlockState state) {
        return state.isAir() || state.getBlock() instanceof BeamLightBlock;
    }

    private static boolean lever(BlockState state, Direction out) {
        return state.isOf(Blocks.LEVER) && state.get(LeverBlock.FACE) == BlockFace.WALL && state.get(LeverBlock.FACING) == out;
    }

    /** The block a missing cell wants (for its name and the preview outline); null for the mouth, which must stay empty. */
    public static @Nullable BlockState wanted(Part part, @Nullable RefineryTheme theme, Direction front) {
        RefineryTheme shown = theme != null ? theme : RefineryTheme.KHUZDUL;
        return switch (part.kind) {
            case HEARTH, MOUTH -> null;
            case BASE, HORSESHOE -> shown.base().getDefaultState();
            case BARS -> shown.bars().getDefaultState();
            case GRAY_POT -> DecorativeBlockRegistryME.GRAY_POT.getDefaultState();
            case POUR_LEVER -> Blocks.LEVER.getDefaultState().with(LeverBlock.FACE, BlockFace.WALL)
                .with(LeverBlock.FACING, right(front));
            case TOP_SLAB -> shown.slab().getDefaultState().with(SlabBlock.TYPE, SlabType.TOP);
            case SIDE_SLAB -> sideSlab(shown, part, front);
            case CHIMNEY -> DecorativeBlockRegistryME.CHIMNEY.getDefaultState();
            case CAULDRON -> Blocks.WATER_CAULDRON.getDefaultState();
            case TABLE -> shown.table().getDefaultState();
            case PLATE -> CookingBlocks.CERAMIC_PLATE.getDefaultState();
            case BELLOWS -> SmithingBlocks.BELLOWS.getDefaultState();
        };
    }

    /** Vertical slabs sit on the half away from their facing; here that is the half nearest the pot. */
    private static BlockState sideSlab(RefineryTheme theme, Part part, Direction front) {
        BlockState state = theme.verticalSlab().getDefaultState();
        if (!state.contains(VerticalSlabBlock.FACING)) {
            return state;
        }
        Direction facing = part.front < 0 ? front.getOpposite() : part.front > 0 ? front : right(front).getOpposite();
        return state.with(VerticalSlabBlock.FACING, facing);
    }

    /** True when the build is whole for the given theme. */
    public static boolean complete(World world, BlockPos hearth, Direction front, @Nullable RefineryTheme theme) {
        return theme != null && missing(world, hearth, front, theme).isEmpty();
    }

    public static int index(Kind kind) {
        for (int i = 0; i < PARTS.size(); i++) {
            if (PARTS.get(i).kind == kind) {
                return i;
            }
        }
        throw new IllegalArgumentException(kind.name());
    }

    /** The Hearth of the formed build a part cell belongs to. */
    public static BlockPos hearthOf(BlockPos cell, Direction front, int index) {
        Part part = PARTS.get(index);
        return cell.offset(right(front), -part.right).down(part.up).offset(front, -part.front);
    }

    // The model is drawn facing south in pixels, its Hearth cell at x16..32, z16..32: +x is "right", +z is "front".

    /** A point given in model pixels, placed in the world for a Hearth at {@code hearth} facing {@code front}. */
    public static Vec3d toWorld(BlockPos hearth, Direction front, double x, double y, double z) {
        Direction right = right(front);
        double r = (x - 24) / 16, f = (z - 24) / 16;
        return new Vec3d(hearth.getX() + 0.5 + right.getOffsetX() * r + front.getOffsetX() * f, hearth.getY() + y / 16,
            hearth.getZ() + 0.5 + right.getOffsetZ() * r + front.getOffsetZ() * f);
    }

    /** A world point in model pixels. */
    public static Vec3d toModel(BlockPos hearth, Direction front, Vec3d point) {
        Direction right = right(front);
        double dx = point.x - hearth.getX() - 0.5, dz = point.z - hearth.getZ() - 0.5;
        return new Vec3d(24 + 16 * (dx * right.getOffsetX() + dz * right.getOffsetZ()), 16 * (point.y - hearth.getY()),
            24 + 16 * (dx * front.getOffsetX() + dz * front.getOffsetZ()));
    }

    /** True when a model-pixel point lies in a generated box (x1, y1, z1, x2, y2, z2), grown by {@code grow} pixels. */
    public static boolean inside(Vec3d p, float[] box, double grow) {
        return p.x >= box[0] - grow && p.x <= box[3] + grow && p.y >= box[1] - grow && p.y <= box[4] + grow
            && p.z >= box[2] - grow && p.z <= box[5] + grow;
    }
}

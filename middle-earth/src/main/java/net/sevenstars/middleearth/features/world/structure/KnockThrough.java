package net.sevenstars.middleearth.features.world.structure;

import net.minecraft.block.Blocks;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.structure.pool.SinglePoolElement;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.StructureWorldAccess;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A corridor walled off by the wall cap because it ran into another part of the same hall gets a doorway knocked through instead:
 * the cap's opening and the rock behind it are cleared when, a few blocks on, the same opening lands in open floor space of
 * another piece. Decided from the pieces' templates, so every chunk carves the same doorway.
 */
public final class KnockThrough {
    private static final Set<Identifier> CAPS = Set.of(MiddleEarth.id("longbeards/rooms/fallback"));
    private static final int REACH = 4; // furthest wall-plus-gap a doorway is knocked through
    // the cap's doorway in its own template: the face column, three high above the floor, two wide
    private static final List<BlockPos> DOORWAY = List.of(new BlockPos(0, 2, 2), new BlockPos(0, 3, 2), new BlockPos(0, 4, 2),
            new BlockPos(0, 2, 3), new BlockPos(0, 3, 3), new BlockPos(0, 4, 3));
    private static final Map<Identifier, Set<Long>> AIR = new ConcurrentHashMap<>();

    private KnockThrough() {}

    public static void apply(StructureWorldAccess world, StructureStart start, BlockBox chunkBox) {
        List<PoolStructurePiece> pieces = new ArrayList<>();
        for (StructurePiece piece : start.getChildren())
            if (piece instanceof PoolStructurePiece pool && template(pool) != null)
                pieces.add(pool);
        StructureTemplateManager templates = world.toServerWorld().getStructureTemplateManager();
        for (PoolStructurePiece cap : pieces) {
            if (!CAPS.contains(template(cap)) || !cap.getBoundingBox().expand(REACH + 1).intersects(chunkBox))
                continue;
            List<BlockPos> carve = carve(cap, pieces, templates);
            for (BlockPos pos : carve)
                if (chunkBox.contains(pos))
                    world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
        }
    }

    // the cells to clear for this cap, empty when nothing open lies close behind it
    public static List<BlockPos> carve(PoolStructurePiece cap, List<PoolStructurePiece> pieces, StructureTemplateManager templates) {
        List<BlockPos> carve = new ArrayList<>();
        for (BlockPos cell : DOORWAY)
            carve.add(world(cap, cell));
        for (int d = 1; d <= REACH; d++) {
            boolean open = true;
            for (BlockPos cell : DOORWAY) {
                BlockPos at = world(cap, cell.add(-d, 0, 0));
                if (!openIn(at, cap, pieces, templates, cell.getY() == 2)) {
                    open = false;
                    break;
                }
            }
            if (open)
                return carve;
            for (BlockPos cell : DOORWAY)
                carve.add(world(cap, cell.add(-d, 0, 0)));
        }
        return List.of();
    }

    // air in another piece's template; the lowest cells must also stand on that piece's floor, so no doorway opens onto a drop
    private static boolean openIn(BlockPos at, PoolStructurePiece cap, List<PoolStructurePiece> pieces, StructureTemplateManager templates, boolean needsFloor) {
        for (PoolStructurePiece piece : pieces) {
            if (piece == cap || !piece.getBoundingBox().contains(at))
                continue;
            Set<Long> air = air(template(piece), templates);
            BlockPos local = local(piece, at);
            if (!air.contains(local.asLong()))
                return false;
            return !needsFloor || !air.contains(local.down().asLong());
        }
        return false;
    }

    private static Set<Long> air(Identifier id, StructureTemplateManager templates) {
        return AIR.computeIfAbsent(id, key -> {
            Set<Long> cells = new HashSet<>();
            templates.getTemplate(key).ifPresent(template -> {
                for (StructureTemplate.StructureBlockInfo info : template.getInfosForBlock(BlockPos.ORIGIN, new StructurePlacementData(), Blocks.AIR))
                    cells.add(info.pos().asLong());
            });
            return cells;
        });
    }

    private static Identifier template(PoolStructurePiece piece) {
        return piece.getPoolElement() instanceof SinglePoolElement single ? single.location.left().orElse(null) : null;
    }

    // pool pieces are placed at their position, turned about it
    private static BlockPos world(PoolStructurePiece piece, BlockPos local) {
        return piece.getPos().add(local.rotate(piece.getRotation()));
    }

    private static BlockPos local(PoolStructurePiece piece, BlockPos world) {
        BlockRotation back = switch (piece.getRotation()) {
            case CLOCKWISE_90 -> BlockRotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> BlockRotation.CLOCKWISE_90;
            default -> piece.getRotation();
        };
        return world.subtract(piece.getPos()).rotate(back);
    }
}

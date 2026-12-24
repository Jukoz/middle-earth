package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.block.PlantBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.utils.BlockTagsME;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

// Farmland joined side by side, a step up or down included, which a bed links to as one
public class Fields {
    // The farmland under a crop, else the block itself
    public static BlockPos soil(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos).getBlock() instanceof PlantBlock && isFarmland(world, pos.down()) ? pos.down() : pos;
    }

    // The start and, when it is farmland, the rest of its field that is within
    public static Set<BlockPos> at(ServerWorld world, BlockPos start, Predicate<BlockPos> within) {
        if(!isFarmland(world, start))
            return Set.of(start);
        Set<BlockPos> field = new LinkedHashSet<>();
        BlockPos.iterateRecursively(start, Integer.MAX_VALUE, Integer.MAX_VALUE, (pos, queue) -> {
            for(Direction side : Direction.Type.HORIZONTAL)
                for(int up = -1; up <= 1; up++)
                    queue.accept(pos.offset(side).up(up));
        }, pos -> {
            if(!pos.equals(start) && !(within.test(pos) && isFarmland(world, pos)))
                return BlockPos.IterationState.SKIP;
            field.add(pos.toImmutable());
            return BlockPos.IterationState.ACCEPT;
        });
        return field;
    }

    // The links with each field's together, nearest the bed first
    public static List<List<BlockPos>> group(ServerWorld world, BlockPos bed, List<BlockPos> links) {
        Set<BlockPos> left = new LinkedHashSet<>(links);
        List<List<BlockPos>> groups = new ArrayList<>();
        while(!left.isEmpty()) {
            List<BlockPos> group = at(world, left.iterator().next(), left::contains).stream().sorted(Comparator.comparingDouble(bed::getSquaredDistance)).toList();
            group.forEach(left::remove);
            groups.add(group);
        }
        return groups;
    }

    // An unloaded position is not, rather than loading its chunk
    private static boolean isFarmland(ServerWorld world, BlockPos pos) {
        return world.isPosLoaded(pos) && world.getBlockState(pos).isIn(BlockTagsME.FARMLANDS);
    }
}

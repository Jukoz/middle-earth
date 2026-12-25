package net.sevenstars.middleearth.enchantments;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;

public class BlockArea {
    // 0 is the center alone, 1 a line of 3, 2 a plus, 3 and up a 3x3
    public static List<BlockPos> around(BlockPos center, Direction along, Direction across, int level) {
        BlockPos front = center.offset(along);
        BlockPos back = center.offset(along.getOpposite());

        List<BlockPos> area = new ArrayList<>(List.of(center));
        if (level >= 1) {
            area.addAll(List.of(front, back));
        }
        if (level >= 2) {
            area.addAll(sides(center, across));
        }
        if (level >= 3) {
            area.addAll(sides(front, across));
            area.addAll(sides(back, across));
        }
        return area;
    }

    private static List<BlockPos> sides(BlockPos pos, Direction across) {
        return List.of(pos.offset(across), pos.offset(across.getOpposite()));
    }
}

package net.sevenstars.middleearth.features.structureedit.server;

import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;

import java.util.List;

class Boxes {
    static BlockPos cornerOf(BlockBox box) {
        return new BlockPos(box.getMinX(), box.getMinY(), box.getMinZ());
    }

    // BlockBox.getDimensions is one less a side
    static Vec3i sizeOf(BlockBox box) {
        return new Vec3i(box.getBlockCountX(), box.getBlockCountY(), box.getBlockCountZ());
    }

    static boolean covers(List<BlockBox> boxes, BlockBox whole) {
        return BlockPos.stream(whole).allMatch(pos -> boxes.stream().anyMatch(box -> box.contains(pos)));
    }
}

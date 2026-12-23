package net.sevenstars.middleearth.features.structureedit;

import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

// Blocks in the world that are saved as one template: a piece of the open session, or a section with its own structure block
public interface EditTarget {
    Identifier template();

    BlockBox box();

    default long volume() {
        return (long) box().getBlockCountX() * box().getBlockCountY() * box().getBlockCountZ();
    }

    // The smallest one there, as a room can lie inside a house. The first of equal ones wins, so sections go before pieces
    static <T extends EditTarget> @Nullable T at(Stream<T> targets, BlockPos pos) {
        return targets.filter(target -> target.box().contains(pos)).min(Comparator.comparingLong(EditTarget::volume)).orElse(null);
    }

    // Measured to the box, so the distance is 0 inside one
    static <T extends EditTarget> @Nullable T atOrNearest(List<T> targets, BlockPos pos) {
        Vec3d from = pos.toCenterPos();
        return targets.stream().min(Comparator.<T>comparingDouble(target -> Box.from(target.box()).squaredMagnitude(from)).thenComparingLong(EditTarget::volume)).orElse(null);
    }
}

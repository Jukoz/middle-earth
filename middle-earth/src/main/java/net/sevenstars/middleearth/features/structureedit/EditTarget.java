package net.sevenstars.middleearth.features.structureedit;

import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;

// Blocks in the world that are saved as one template: a piece of the open session, or a section with its own structure block
public interface EditTarget {
    Identifier template();

    BlockBox box();

    default long volume() {
        return volume(box());
    }

    static long volume(BlockBox box) {
        return (long) box.getBlockCountX() * box.getBlockCountY() * box.getBlockCountZ();
    }
}

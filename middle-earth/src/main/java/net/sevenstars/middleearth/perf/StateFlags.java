package net.sevenstars.middleearth.perf;

import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.registry.tag.BlockTags;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;

/**
 * Leaf, tree-wood and natural-ground answers kept on each block state. Scanners that walk whole chunks (the far-view
 * tree cache) asked the tag sets for every block, which was most of their time. Worked out once per state and again
 * after tags reload.
 */
public final class StateFlags {
    public static final int LEAF = 1, TREE_WOOD = 2, NATURAL = 4;
    private static final int KNOWN = 1 << 7;
    private static volatile int epoch = 1;

    static {
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> epoch++);
    }

    private StateFlags() {
    }

    /** Nothing to stand on: vines, hanging moss and roots, lichen, flowers and the like. */
    public static boolean hangsLoose(BlockState s) {
        return s.getCollisionShape(net.minecraft.world.EmptyBlockView.INSTANCE, net.minecraft.util.math.BlockPos.ORIGIN).isEmpty();
    }

    public static boolean isLeaf(BlockState s) {
        return (flags(s) & LEAF) != 0;
    }

    public static boolean isTreeWood(BlockState s) {
        return (flags(s) & TREE_WOOD) != 0;
    }

    public static boolean isNatural(BlockState s) {
        return (flags(s) & NATURAL) != 0;
    }

    public static int flags(BlockState s) {
        Holder h = (Holder) s;
        int stored = h.middleearth$stateFlags(), e = epoch;
        if ((stored >>> 8) == e && (stored & KNOWN) != 0) return stored & 0x7F;
        int f = 0;
        if (s.isIn(BlockTags.LEAVES) || s.getBlock() instanceof LeavesBlock) f |= LEAF;
        if (TreeParts.isTreeWood(s)) f |= TREE_WOOD;
        if (s.isIn(BlockTags.DIRT) || s.isIn(BlockTags.SAND) || s.isIn(BlockTags.BASE_STONE_OVERWORLD) || s.isIn(BlockTags.SNOW)
                || s.isIn(BlockTags.ICE) || s.isIn(BlockTags.TERRACOTTA) || s.isOf(Blocks.GRAVEL) || s.isOf(Blocks.CLAY) || s.isOf(Blocks.MOSS_BLOCK))
            f |= NATURAL;
        h.middleearth$setStateFlags(e << 8 | KNOWN | f);
        return f;
    }

    public interface Holder {
        int middleearth$stateFlags();

        void middleearth$setStateFlags(int flags);
    }
}

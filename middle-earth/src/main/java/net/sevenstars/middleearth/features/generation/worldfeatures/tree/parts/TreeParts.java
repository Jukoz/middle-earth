package net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.state.property.BooleanProperty;
import net.sevenstars.middleearth.features.building.sets.BlockRecordTypes;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shaped wood (slabs, vertical slabs, stairs, walls, fences, branches, boughs) placed by tree generation carries tree_part=true.
 * Such pieces count as logs for leaves, Tree Feller and drops (one log of their wood set), while the same
 * blocks placed by players keep their normal behaviour.
 */
public final class TreeParts {
    public static final BooleanProperty TREE_PART = BooleanProperty.of("tree_part");

    private static final Map<Block, Block> LOG_OF_PART = new LinkedHashMap<>();
    private static final Map<Block, BlockRecordTypes.WoodSet> SET_OF_LOG = new HashMap<>();

    private TreeParts() {
    }

    public static void register(BlockRecordTypes.WoodSet set) {
        SET_OF_LOG.put(set.log(), set);
        for (Block part : new Block[]{set.slab(), set.verticalSlab(), set.stairs(), set.wall(), set.fence(), set.branch(), set.bough()}) {
            if (part.getDefaultState().contains(TREE_PART)) {
                LOG_OF_PART.put(part, set.log());
            }
        }
    }

    public static boolean isTreePart(BlockState state) {
        return state.contains(TREE_PART) && state.get(TREE_PART);
    }

    /** Logs, wood and generated tree parts: whatever holds leaves up and Tree Feller follows. */
    public static boolean isTreeWood(BlockState state) {
        return state.isIn(BlockTags.LOGS) || isTreePart(state);
    }

    @Nullable
    public static BlockRecordTypes.WoodSet setForLog(Block log) {
        return SET_OF_LOG.get(log);
    }

    @Nullable
    public static Block logForPart(Block part) {
        return LOG_OF_PART.get(part);
    }

    public static Collection<Block> parts() {
        return Collections.unmodifiableSet(LOG_OF_PART.keySet());
    }
}

package net.sevenstars.middleearth.block.registration;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.features.building.sets.builders.StoneBlockSetBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Flecked stones, one for each pair of rocks that meet in the world (a chert-style mix: the first rock's flecks in
 * the second), and the marbles. Geology asks {@link #between} where two rocks touch.
 */
public final class StoneTransitionsME {
    public record Transition(String fleck, String ground, Block block) {}

    public static final List<Transition> ALL = new ArrayList<>();
    private static volatile Map<Block, Map<Block, BlockState>> byRocks;

    private static final String[] PAIRS = {
            "arenite", "ashenstone",
            "arenite", "deepslate",
            "sandstone", "arenite",
            "arenite", "slate",
            "arenite", "stone",
            "travertine", "arenite",
            "ashenstone", "calcite",
            "ashenstone", "deepslate",
            "ashenstone", "diorite",
            "granite", "ashenstone",
            "limestone", "ashenstone",
            "sandstone", "ashenstone",
            "ashenstone", "slate",
            "smooth_basalt", "ashenstone",
            "ashenstone", "stone",
            "travertine", "ashenstone",
            "khagalaban", "blue_tuff",
            "blue_tuff", "stone",
            "hematite", "burzulaban",
            "burzulaban", "stone",
            "chalk", "calcite",
            "calcite", "deepslate",
            "calcite", "diorite",
            "galonn", "calcite",
            "granite", "calcite",
            "calcite", "slate",
            "calcite", "stone",
            "limestone", "chalk",
            "chalk", "slate",
            "chalk", "stone",
            "ironstone", "deepslate",
            "nurgon", "deepslate",
            "deepslate", "slate",
            "smooth_basalt", "deepslate",
            "deepslate", "stone",
            "granite", "diorite",
            "diorite", "stone",
            "gabbro", "slate",
            "gabbro", "stone",
            "galonn", "khagalaban",
            "limestone", "galonn",
            "galonn", "slate",
            "galonn", "stone",
            "granite", "slate",
            "granite", "smooth_basalt",
            "granite", "stone",
            "hematite", "stone",
            "ironstone", "slate",
            "ironstone", "stone",
            "limestone", "khagalaban",
            "khagalaban", "stone",
            "limestone", "slate",
            "limestone", "stone",
            "travertine", "limestone",
            "medgon", "nurgon",
            "sandstone", "slate",
            "sandstone", "stone",
            "smooth_basalt", "slate",
            "slate", "stone",
            "smooth_basalt", "stone",
            "travertine", "stone"

    };

    public static final Block BLUE_MARBLE = marble("blue_marble");
    public static final Block GREEN_MARBLE = marble("green_marble");
    public static final Block RED_MARBLE = marble("red_marble");

    static {
        for (int i = 0; i < PAIRS.length; i += 2) {
            String a = PAIRS[i], b = PAIRS[i + 1];
            Block block = BlockRegistryME.registerStoneBlock(a + "_flecked_" + b, Block::new,
                    AbstractBlock.Settings.copy(Blocks.STONE), true);
            ALL.add(new Transition(a, b, block));
        }
    }

    private static Block marble(String name) {
        return BlockRegistryME.registerStoneBlock(name, Block::new, AbstractBlock.Settings.copy(Blocks.STONE), true);
    }

    /** The transition stone between two rocks, or null when they have none. */
    public static BlockState between(Block a, Block b) {
        Map<Block, Map<Block, BlockState>> map = byRocks;
        if (map == null) {
            Map<Block, Map<Block, BlockState>> built = new HashMap<>();
            for (Transition t : ALL) {
                for (Block ra : rocks(t.fleck())) {
                    for (Block rb : rocks(t.ground())) {
                        built.computeIfAbsent(ra, k -> new HashMap<>()).put(rb, t.block().getDefaultState());
                        built.computeIfAbsent(rb, k -> new HashMap<>()).put(ra, t.block().getDefaultState());
                    }
                }
            }
            map = built;
            byRocks = map;
        }
        Map<Block, BlockState> row = map.get(a);
        return row == null ? null : row.get(b);
    }

    // a rock name stands for the vanilla block of that name and the base of the stone set of that name
    private static List<Block> rocks(String name) {
        List<Block> out = new ArrayList<>();
        Identifier vanilla = Identifier.ofVanilla(name);
        if (Registries.BLOCK.containsId(vanilla)) out.add(Registries.BLOCK.get(vanilla));
        for (StoneBlockSetBuilder set : StoneBlockSetRegistryME.stoneSetsList) {
            if (set.setName.equals(name) && set.baseBlocks != null && !out.contains(set.baseBlocks.base())) out.add(set.baseBlocks.base());
        }
        return out;
    }

    public static void register() {
    }

    private StoneTransitionsME() {
    }
}

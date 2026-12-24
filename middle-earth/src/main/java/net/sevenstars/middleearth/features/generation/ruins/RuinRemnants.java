package net.sevenstars.middleearth.features.generation.ruins;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BrushableBlockEntity;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldAccess;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks;

import java.util.Map;

// Which leavings each old site has lying about, and the brushing tables they give. A site's buried ground rolls
// archaeology/<site>; a heap rolls archaeology/<site>/<kind>. The kinds a site lists are the ones it has tables for
public final class RuinRemnants {
    public enum Kind {
        RUBBLE("rubble"), WRECKAGE("wreckage"), CRATE("crate"), URN("urn");

        final String table;

        Kind(String table) {
            this.table = table;
        }

        public Block block() {
            return switch (this) {
                case RUBBLE -> RuinTrapBlocks.RUBBLE_PILE;
                case WRECKAGE -> RuinTrapBlocks.BONE_WRECKAGE;
                case CRATE -> RuinTrapBlocks.ROTTED_CRATE_PILE;
                case URN -> RuinTrapBlocks.BROKEN_URN_PILE;
            };
        }
    }

    // relative weights of the heaps found at each site
    private static final Map<String, Map<Kind, Integer>> HEAPS = Map.of(
            "eregion", Map.of(Kind.RUBBLE, 4, Kind.URN, 3, Kind.CRATE, 2, Kind.WRECKAGE, 1),
            "himring", Map.of(Kind.WRECKAGE, 4, Kind.RUBBLE, 3, Kind.CRATE, 2, Kind.URN, 1),
            "sunken_ruin", Map.of(Kind.URN, 3, Kind.RUBBLE, 2, Kind.WRECKAGE, 1),
            "tol_fuin", Map.of(Kind.RUBBLE, 3, Kind.CRATE, 2, Kind.WRECKAGE, 2),
            "barrow_downs", Map.of(Kind.WRECKAGE, 3, Kind.URN, 2, Kind.RUBBLE, 1),
            "misty_caves", Map.of(Kind.RUBBLE, 4, Kind.CRATE, 3, Kind.WRECKAGE, 1));

    private static final Kind[] ORDER = Kind.values();

    private RuinRemnants() {
    }

    public static boolean hasHeaps(String site) {
        return HEAPS.containsKey(site);
    }

    // the heap kind for a roll in [0, 1), or null when the site has none
    public static Kind heap(String site, double roll) {
        Map<Kind, Integer> weights = HEAPS.get(site);
        if (weights == null) return null;
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        double pick = roll * total;
        for (Kind kind : ORDER) {
            Integer w = weights.get(kind);
            if (w == null) continue;
            if ((pick -= w) < 0) return kind;
        }
        return null;
    }

    public static RegistryKey<LootTable> groundTable(String site) {
        return RegistryKey.of(RegistryKeys.LOOT_TABLE, MiddleEarth.id("archaeology/" + site));
    }

    public static RegistryKey<LootTable> heapTable(String site, Kind kind) {
        return RegistryKey.of(RegistryKeys.LOOT_TABLE, MiddleEarth.id("archaeology/" + site + "/" + kind.table));
    }

    // the buried form of a floor block, or null when it has none
    public static Block buried(BlockState floor) {
        if (floor.isOf(Blocks.GRAVEL)) return RuinTrapBlocks.BURIED_GRAVEL;
        if (floor.isOf(Blocks.SAND)) return RuinTrapBlocks.BURIED_SAND;
        if (floor.isOf(Blocks.DIRT) || floor.isOf(Blocks.COARSE_DIRT) || floor.isOf(Blocks.ROOTED_DIRT)) return RuinTrapBlocks.BURIED_DIRT;
        if (floor.isOf(Blocks.MUD)) return RuinTrapBlocks.BURIED_MUD;
        if (floor.getBlock() == net.sevenstars.middleearth.block.registration.BlockRegistryME.SILT) return RuinTrapBlocks.BURIED_SILT;
        return null;
    }

    // puts a brushable block with its table at the position, written straight into the world
    public static void place(WorldAccess world, BlockPos pos, Block block, RegistryKey<LootTable> table, long seed) {
        world.setBlockState(pos, block.getDefaultState(), Block.NOTIFY_LISTENERS);
        if (world.getBlockEntity(pos) instanceof BrushableBlockEntity brushable) brushable.setLootTable(table, seed);
    }
}

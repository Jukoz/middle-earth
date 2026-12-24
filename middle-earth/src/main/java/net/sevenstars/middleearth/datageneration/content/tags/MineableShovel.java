package net.sevenstars.middleearth.datageneration.content.tags;

import net.minecraft.block.Block;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;

import java.util.ArrayList;
import java.util.List;

public class MineableShovel {
    public static List<Block> blocks = new ArrayList<>() {
    {
        add(BlockRegistryME.ASH_BLOCK);
        add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.DISTURBED_GRAVEL);
        add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.DISTURBED_SAND);
        add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.BURIED_GRAVEL);
        add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.BURIED_SAND);
        add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.DISTURBED_DIRT);
        add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.DISTURBED_MUD);
        add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.DISTURBED_SILT);
        add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.BURIED_DIRT);
        add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.BURIED_MUD);
        add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.BURIED_SILT);
        addAll(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.PILES);
        add(BlockRegistryME.RIVER_SAND);
        add(BlockRegistryME.BLACK_SAND);
        add(BlockRegistryME.WHITE_SAND);
        add(BlockRegistryME.SNOWY_GRASS_BLOCK);
        add(NatureBlockRegistryME.OLD_PODZOL);
        add(NatureBlockRegistryME.LORIEN_PODZOL);

        add(BlockRegistryME.GRASSY_DIRT);
        add(BlockRegistryME.GRASSY_DIRT_SLAB);
        add(BlockRegistryME.GRASSY_DIRT_STAIRS);

        add(BlockRegistryME.CHALKSOIL_GRASS_BLOCK);
        add(BlockRegistryME.CHALKSOIL);
        add(BlockRegistryME.CHALKSOIL_SLAB);
        add(BlockRegistryME.CHALKSOIL_STAIRS);
        add(BlockRegistryME.GRASSY_CHALKSOIL);
        add(BlockRegistryME.GRASSY_CHALKSOIL_SLAB);
        add(BlockRegistryME.GRASSY_CHALKSOIL_STAIRS);
        add(BlockRegistryME.COARSE_CHALKSOIL);
        add(BlockRegistryME.COARSE_CHALKSOIL_SLAB);
        add(BlockRegistryME.COARSE_CHALKSOIL_STAIRS);
        add(BlockRegistryME.CHALKSOIL_PATH);
        add(BlockRegistryME.CHALKSOIL_FARMLAND);

        add(BlockRegistryME.LOAM_GRASS_BLOCK);
        add(BlockRegistryME.LOAM);
        add(BlockRegistryME.LOAM_SLAB);
        add(BlockRegistryME.LOAM_STAIRS);
        add(BlockRegistryME.GRASSY_LOAM);
        add(BlockRegistryME.GRASSY_LOAM_SLAB);
        add(BlockRegistryME.GRASSY_LOAM_STAIRS);
        add(BlockRegistryME.COARSE_LOAM);
        add(BlockRegistryME.COARSE_LOAM_SLAB);
        add(BlockRegistryME.COARSE_LOAM_STAIRS);
        add(BlockRegistryME.LOAM_PATH);
        add(BlockRegistryME.LOAM_FARMLAND);

        add(BlockRegistryME.PEAT_GRASS_BLOCK);
        add(BlockRegistryME.PEAT);
        add(BlockRegistryME.PEAT_SLAB);
        add(BlockRegistryME.PEAT_STAIRS);
        add(BlockRegistryME.GRASSY_PEAT);
        add(BlockRegistryME.GRASSY_PEAT_SLAB);
        add(BlockRegistryME.GRASSY_PEAT_STAIRS);
        add(BlockRegistryME.COARSE_PEAT);
        add(BlockRegistryME.COARSE_PEAT_SLAB);
        add(BlockRegistryME.COARSE_PEAT_STAIRS);
        add(BlockRegistryME.PEAT_PATH);
        add(BlockRegistryME.PEAT_FARMLAND);

        add(BlockRegistryME.SILT_GRASS_BLOCK);
        add(BlockRegistryME.SILT);
        add(BlockRegistryME.SILT_SLAB);
        add(BlockRegistryME.SILT_STAIRS);
        add(BlockRegistryME.GRASSY_SILT);
        add(BlockRegistryME.GRASSY_SILT_SLAB);
        add(BlockRegistryME.GRASSY_SILT_STAIRS);
        add(BlockRegistryME.COARSE_SILT);
        add(BlockRegistryME.COARSE_SILT_SLAB);
        add(BlockRegistryME.COARSE_SILT_STAIRS);
        add(BlockRegistryME.SILT_PATH);
        add(BlockRegistryME.SILT_FARMLAND);

        add(BlockRegistryME.TURF);
        add(BlockRegistryME.TURF_SLAB);
        add(BlockRegistryME.TURF_STAIRS);
        add(BlockRegistryME.TURF_VERTICAL_SLAB);

        add(BlockRegistryME.MIRE);
        add(BlockRegistryME.MIRE_SLAB);
        add(BlockRegistryME.MIRE_STAIRS);

        add(BlockRegistryME.ASHEN_SAND);
        add(BlockRegistryME.ASHEN_SAND_LAYER);
        add(BlockRegistryME.PALE_ASH);
        add(BlockRegistryME.PALE_ASH_LAYER);

        add(BlockRegistryME.ASHEN_GRAVEL);
        add(BlockRegistryME.ASHEN_GRAVEL_LAYER);
        for (var g : net.sevenstars.middleearth.block.registration.StoneGravelsME.ALL) {
            add(g.gravel());
            add(g.layer());
        }

        add(BlockRegistryME.WASTE_PILE);
        add(BlockRegistryME.WASTE_PILE_LAYER);

        add(BlockRegistryME.DRY_DIRT);
        add(BlockRegistryME.DRY_DIRT_SLAB);
        add(BlockRegistryME.DRY_DIRT_STAIRS);

        add(BlockRegistryME.FOUL_DIRT);
        add(BlockRegistryME.FOUL_DIRT_SLAB);
        add(BlockRegistryME.FOUL_DIRT_STAIRS);

        add(BlockRegistryME.DIRTY_ROOTS);
        add(BlockRegistryME.DIRTY_ROOTS_SLAB);
        add(BlockRegistryME.DIRTY_ROOTS_STAIRS);

        add(BlockRegistryME.ASHEN_DIRT);
        add(BlockRegistryME.ASHEN_DIRT_SLAB);
        add(BlockRegistryME.ASHEN_DIRT_STAIRS);

        add(BlockRegistryME.COBBLY_ASHEN_DIRT);
        add(BlockRegistryME.COBBLY_ASHEN_DIRT_SLAB);
        add(BlockRegistryME.COBBLY_ASHEN_DIRT_STAIRS);

        add(BlockRegistryME.COBBLY_DIRT);
        add(BlockRegistryME.COBBLY_DIRT_SLAB);
        add(BlockRegistryME.COBBLY_DIRT_STAIRS);

        add(BlockRegistryME.SNOWY_DIRT);
        add(BlockRegistryME.SNOWY_DIRT_SLAB);
        add(BlockRegistryME.SNOWY_DIRT_STAIRS);
    }};
}

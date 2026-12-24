package net.sevenstars.middleearth.datageneration.content.tags;

import net.sevenstars.middleearth.features.smithing.SmithingBlocks;

import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.minecraft.block.Block;

import java.util.ArrayList;
import java.util.List;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;

public class MineablePickaxe {
    public static List<Block> baseStoneOverworld = new ArrayList<>() {
        {

        }
    };

    public static List<Block> blocks = new ArrayList<>() {
        {
            for (var t : net.sevenstars.middleearth.block.registration.StoneTransitionsME.ALL) {
                add(t.block());
                baseStoneOverworld.add(t.block());
            }
            for (Block marble : List.of(net.sevenstars.middleearth.block.registration.StoneTransitionsME.BLUE_MARBLE,
                    net.sevenstars.middleearth.block.registration.StoneTransitionsME.GREEN_MARBLE,
                    net.sevenstars.middleearth.block.registration.StoneTransitionsME.RED_MARBLE)) {
                add(marble);
                baseStoneOverworld.add(marble);
            }
            add(BlockRegistryME.POINTED_GALONN);
            add(BlockRegistryME.POINTED_CALCITE);
            add(BlockRegistryME.POINTED_BASALT);
            add(BlockRegistryME.POINTED_LIMESTONE);
            add(BlockRegistryME.POINTED_DOLOMITE);
            add(BlockRegistryME.POINTED_IZHERABAN);
            add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.LOOSE_FLAGSTONE);
            add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.DART_SLIT);
            add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.SLUICE_GRATE);
            add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.CRACKED_CEILING);
            add(net.sevenstars.middleearth.block.special.ruintraps.RuinTrapBlocks.ROTTEN_FLOOR);

            add(DecorativeBlockRegistryME.STONE_LECTERN);
            add(DecorativeBlockRegistryME.CHISELED_DOLOMITE_BOOKSHELF);
            add(DecorativeBlockRegistryME.DOLOMITE_BOOKSHELF);

            add(DecorativeBlockRegistryME.BASALT_STATUE);
            add(DecorativeBlockRegistryME.CALCITE_STATUE);
            add(DecorativeBlockRegistryME.DEEPSLATE_STATUE);
            add(DecorativeBlockRegistryME.DIORITE_STATUE);
            add(DecorativeBlockRegistryME.GABBRO_STATUE);
            add(DecorativeBlockRegistryME.GALONN_STATUE);
            add(DecorativeBlockRegistryME.NOLDORIN_STATUE);
            add(DecorativeBlockRegistryME.NOLDORIN_STATUE_AGED);
            add(DecorativeBlockRegistryME.NOLDORIN_STATUE_CRACKED);
            add(DecorativeBlockRegistryME.NOLDORIN_STATUE_MOSSY);
            add(DecorativeBlockRegistryME.NOLDORIN_STATUE_RUINED);
            add(DecorativeBlockRegistryME.NOLDORIN_MOSAIC);
            add(DecorativeBlockRegistryME.KHAGALABAN_STATUE);
            add(DecorativeBlockRegistryME.MEDGON_SPIKE);
            add(DecorativeBlockRegistryME.PUMICE_STATUE);
            add(DecorativeBlockRegistryME.TUFF_STATUE);
            add(DecorativeBlockRegistryME.ZIGILABAN_STATUE);
            net.sevenstars.middleearth.block.registration.StatueRemnantsME.ALL.forEach(r -> add(r.block()));

            add(DecorativeBlockRegistryME.CRUDE_ROD);
            add(DecorativeBlockRegistryME.TREATED_STEEL_ROD);

            add(BlockRegistryME.BURZUM_SPIKES);

            add(DecorativeBlockRegistryME.BRONZE_CHAIN);
            add(DecorativeBlockRegistryME.BRASS_CHAIN);
            add(DecorativeBlockRegistryME.BRONZE_BROAD_CHAIN);
            add(DecorativeBlockRegistryME.BRASS_BROAD_CHAIN);
            add(DecorativeBlockRegistryME.CRUDE_CHAIN);
            add(DecorativeBlockRegistryME.CRUDE_BROAD_CHAIN);
            add(DecorativeBlockRegistryME.SPIKY_CHAIN);
            add(DecorativeBlockRegistryME.WATERING_CAN);

            add(DecorativeBlockRegistryME.CHIMNEY);

            add(BlockRegistryME.RAW_MITHRIL_BLOCK);
            add(BlockRegistryME.MITHRIL_BLOCK);
            add(BlockRegistryME.THIKIL_MAHALUL_BLOCK);
            add(BlockRegistryME.RAW_TIN_BLOCK);
            add(BlockRegistryME.RAW_ZINC_BLOCK);
            add(BlockRegistryME.TIN_BLOCK);
            add(BlockRegistryME.ZINC_BLOCK);
            add(BlockRegistryME.RAW_LEAD_BLOCK);
            add(BlockRegistryME.LEAD_BLOCK);
            add(BlockRegistryME.RAW_SILVER_BLOCK);
            add(BlockRegistryME.SILVER_BLOCK);

            add(BlockRegistryME.BRONZE_BLOCK);
            add(BlockRegistryME.BRASS_BLOCK);
            add(BlockRegistryME.CRUDE_BLOCK);
            add(BlockRegistryME.STEEL_BLOCK);
            add(BlockRegistryME.KHAZAD_STEEL_BLOCK);
            add(BlockRegistryME.EDHEL_STEEL_BLOCK);
            add(BlockRegistryME.BURZUM_STEEL_BLOCK);

            add(BlockRegistryME.ADAMANT_BLOCK);
            add(BlockRegistryME.RUBY_BLOCK);
            add(NatureBlockRegistryME.GEM_ORE);
            add(BlockRegistryME.BERYL_BLOCK);
            add(BlockRegistryME.HADORITE_BLOCK);
            add(BlockRegistryME.OPAL_BLOCK);
            add(BlockRegistryME.ONYX_BLOCK);
            add(BlockRegistryME.MOONSTONE_BLOCK);
            add(BlockRegistryME.SAPPHIRE_BLOCK);

            add(DecorativeBlockRegistryME.BIG_BRAZIER);
            add(DecorativeBlockRegistryME.SMALL_BRAZIER);

            add(DecorativeBlockRegistryME.GILDED_BIG_BRAZIER);
            add(DecorativeBlockRegistryME.GILDED_SMALL_BRAZIER);

            add(DecorativeBlockRegistryME.FIRE_BOWL);
            add(DecorativeBlockRegistryME.BONFIRE);

            add(DecorativeBlockRegistryME.SCONCE);
            add(DecorativeBlockRegistryME.WALL_SCONCE);

            add(DecorativeBlockRegistryME.GILDED_SCONCE);
            add(DecorativeBlockRegistryME.GILDED_WALL_SCONCE);

            add(DecorativeBlockRegistryME.ORCISH_SCONCE);
            add(DecorativeBlockRegistryME.ORCISH_WALL_SCONCE);

            add(BlockRegistryME.BRONZE_DOOR);
            add(BlockRegistryME.BRASS_DOOR);
            add(BlockRegistryME.CRUDE_DOOR);
            add(BlockRegistryME.TREATED_STEEL_DOOR);
            add(BlockRegistryME.BRONZE_TRAPDOOR);
            add(BlockRegistryME.BRASS_TRAPDOOR);
            add(BlockRegistryME.CRUDE_TRAPDOOR);
            add(BlockRegistryME.TREATED_STEEL_TRAPDOOR);

            add(BlockRegistryME.BRONZE_BARS);
            add(BlockRegistryME.BRASS_BARS);
            add(BlockRegistryME.CRUDE_BARS);
            add(BlockRegistryME.TREATED_STEEL_BARS);
            add(BlockRegistryME.BURZUM_BARS);
            add(BlockRegistryME.GILDED_BARS);

            add(SmithingBlocks.FORGE);
            add(SmithingBlocks.DWARVEN_FORGE);
            add(SmithingBlocks.ELVEN_FORGE);
            add(SmithingBlocks.ORCISH_FORGE);
            add(SmithingBlocks.CRUCIBLE);
            add(SmithingBlocks.FOUNDRY);
            add(SmithingBlocks.DWARVEN_FOUNDRY);
            add(SmithingBlocks.ELVEN_FOUNDRY);
            add(SmithingBlocks.ORCISH_FOUNDRY);
            add(SmithingBlocks.COAL_FORGE);
            add(SmithingBlocks.CASTING_BENCH);

            add(SmithingBlocks.STONE_ANVIL);
            add(SmithingBlocks.TREATED_ANVIL);
            add(SmithingBlocks.DWARVEN_TREATED_ANVIL);
            add(SmithingBlocks.ELVEN_TREATED_ANVIL);
            add(SmithingBlocks.ORCISH_TREATED_ANVIL);

            add(DecorativeBlockRegistryME.GREAT_GONDORIAN_GATE);

            add(DecorativeBlockRegistryME.GREAT_DWARVEN_GATE);
            add(DecorativeBlockRegistryME.HIDDEN_DWARVEN_DOOR);

            add(DecorativeBlockRegistryME.GREAT_ORCISH_GATE);

            add(DecorativeBlockRegistryME.TORCH_OF_ORTHANC);

            add(BlockRegistryME.SILVER_BARS);

            add(BlockRegistryME.COPPER_BARS);
            add(BlockRegistryME.EXPOSED_COPPER_BARS);
            add(BlockRegistryME.WEATHERED_COPPER_BARS);
            add(BlockRegistryME.OXIDIZED_COPPER_BARS);

            add(BlockRegistryME.WAXED_COPPER_BARS);
            add(BlockRegistryME.WAXED_EXPOSED_COPPER_BARS);
            add(BlockRegistryME.WAXED_WEATHERED_COPPER_BARS);
            add(BlockRegistryME.WAXED_OXIDIZED_COPPER_BARS);

            add(BlockRegistryME.WATTLE_AND_BRICK);
            add(BlockRegistryME.WATTLE_AND_BRICK_CROSS);
            add(BlockRegistryME.WATTLE_AND_BRICK_RIGHT);
            add(BlockRegistryME.WATTLE_AND_BRICK_LEFT);
            add(BlockRegistryME.WATTLE_AND_BRICK_PILLAR);
            add(BlockRegistryME.WATTLE_AND_BRICK_DIAMOND);

            add(BlockRegistryME.WATTLE_AND_WHITE_DAUB);
            add(BlockRegistryME.WATTLE_AND_WHITE_DAUB_CROSS);
            add(BlockRegistryME.WATTLE_AND_WHITE_DAUB_RIGHT);
            add(BlockRegistryME.WATTLE_AND_WHITE_DAUB_LEFT);
            add(BlockRegistryME.WATTLE_AND_WHITE_DAUB_PILLAR);
            add(BlockRegistryME.WATTLE_AND_WHITE_DAUB_DIAMOND);

            add(BlockRegistryME.BLACK_WATTLE_AND_WHITE_DAUB);
            add(BlockRegistryME.BLACK_WATTLE_AND_WHITE_DAUB_CROSS);
            add(BlockRegistryME.BLACK_WATTLE_AND_WHITE_DAUB_RIGHT);
            add(BlockRegistryME.BLACK_WATTLE_AND_WHITE_DAUB_LEFT);
            add(BlockRegistryME.BLACK_WATTLE_AND_WHITE_DAUB_PILLAR);
            add(BlockRegistryME.BLACK_WATTLE_AND_WHITE_DAUB_DIAMOND);

            add(BlockRegistryME.GREEN_WATTLE_AND_WHITE_DAUB);
            add(BlockRegistryME.GREEN_WATTLE_AND_WHITE_DAUB_CROSS);
            add(BlockRegistryME.GREEN_WATTLE_AND_WHITE_DAUB_RIGHT);
            add(BlockRegistryME.GREEN_WATTLE_AND_WHITE_DAUB_LEFT);
            add(BlockRegistryME.GREEN_WATTLE_AND_WHITE_DAUB_PILLAR);
            add(BlockRegistryME.GREEN_WATTLE_AND_WHITE_DAUB_DIAMOND);

            add(BlockRegistryME.RED_WATTLE_AND_WHITE_DAUB);
            add(BlockRegistryME.RED_WATTLE_AND_WHITE_DAUB_CROSS);
            add(BlockRegistryME.RED_WATTLE_AND_WHITE_DAUB_RIGHT);
            add(BlockRegistryME.RED_WATTLE_AND_WHITE_DAUB_LEFT);
            add(BlockRegistryME.RED_WATTLE_AND_WHITE_DAUB_PILLAR);
            add(BlockRegistryME.RED_WATTLE_AND_WHITE_DAUB_DIAMOND);

            add(BlockRegistryME.DARK_WATTLE_AND_DARK_DAUB);
            add(BlockRegistryME.DARK_WATTLE_AND_DARK_DAUB_CROSS);
            add(BlockRegistryME.DARK_WATTLE_AND_DARK_DAUB_RIGHT);
            add(BlockRegistryME.DARK_WATTLE_AND_DARK_DAUB_LEFT);
            add(BlockRegistryME.DARK_WATTLE_AND_DARK_DAUB_PILLAR);
            add(BlockRegistryME.DARK_WATTLE_AND_DARK_DAUB_DIAMOND);

            add(BlockRegistryME.WATTLE_AND_YELLOW_DAUB);
            add(BlockRegistryME.WATTLE_AND_YELLOW_DAUB_CROSS);
            add(BlockRegistryME.WATTLE_AND_YELLOW_DAUB_RIGHT);
            add(BlockRegistryME.WATTLE_AND_YELLOW_DAUB_LEFT);
            add(BlockRegistryME.WATTLE_AND_YELLOW_DAUB_PILLAR);
            add(BlockRegistryME.WATTLE_AND_YELLOW_DAUB_DIAMOND);
        }
    };
}

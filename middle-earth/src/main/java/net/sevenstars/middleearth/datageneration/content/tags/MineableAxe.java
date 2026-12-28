package net.sevenstars.middleearth.datageneration.content.tags;

import net.sevenstars.middleearth.features.storage.StorageBlocks;

import net.sevenstars.middleearth.features.smithing.SmithingBlocks;

import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.minecraft.block.Block;

import java.util.ArrayList;
import java.util.List;

public class MineableAxe {
    public static List<Block> blocks = new ArrayList<>() {
        {
            add(DecorativeBlockRegistryME.BLUE_CUSHION);
            add(DecorativeBlockRegistryME.BROWN_CUSHION);
            add(DecorativeBlockRegistryME.DARK_BLUE_CUSHION);
            add(DecorativeBlockRegistryME.DARK_BROWN_CUSHION);
            add(DecorativeBlockRegistryME.DARK_GREEN_CUSHION);
            add(DecorativeBlockRegistryME.DARK_RED_CUSHION);
            add(DecorativeBlockRegistryME.GREEN_CUSHION);
            add(DecorativeBlockRegistryME.RED_CUSHION);

            add(NatureBlockRegistryME.PINE_BRANCHES);
            add(NatureBlockRegistryME.MIRKWOOD_ROOTS);

            add(BlockRegistryME.AGED_WOOD_DOOR);
            add(DecorativeBlockRegistryME.BLUE_HOBBIT_DOOR);
            add(DecorativeBlockRegistryME.GREEN_HOBBIT_DOOR);
            add(DecorativeBlockRegistryME.LIGHT_BLUE_HOBBIT_DOOR);
            add(DecorativeBlockRegistryME.RED_HOBBIT_DOOR);
            add(DecorativeBlockRegistryME.YELLOW_HOBBIT_DOOR);
            add(DecorativeBlockRegistryME.LARCH_HOBBIT_DOOR);
            add(DecorativeBlockRegistryME.SPRUCE_HOBBIT_DOOR);
            add(DecorativeBlockRegistryME.TALL_BLACK_PINE_DOOR);
            add(DecorativeBlockRegistryME.TALL_FIR_DOOR);
            add(DecorativeBlockRegistryME.OAK_STABLE_DOOR);
            add(DecorativeBlockRegistryME.REINFORCED_BLACK_PINE_DOOR);
            add(DecorativeBlockRegistryME.REINFORCED_SPRUCE_DOOR);
            add(DecorativeBlockRegistryME.SIMPLE_LARCH_GATE);
            add(DecorativeBlockRegistryME.RICKETY_SIMPLE_LARCH_DOOR);
            add(DecorativeBlockRegistryME.SPRUCE_STABLE_DOOR);
            add(DecorativeBlockRegistryME.LARGE_STURDY_DOOR);
            add(DecorativeBlockRegistryME.LARGE_BEECH_FENCE_GATE);
            add(DecorativeBlockRegistryME.VARNISHED_DWARVEN_DOOR);
            add(DecorativeBlockRegistryME.RUINED_DWARVEN_DOOR);
            add(DecorativeBlockRegistryME.GREAT_ELVEN_GATE);

            add(StorageBlocks.THIN_BARREL);
            add(StorageBlocks.SMALL_CRATE);

            add(StorageBlocks.BEECH_COFFER);
            add(StorageBlocks.CHESTNUT_COFFER);
            add(StorageBlocks.FIR_COFFER);
            add(StorageBlocks.LARCH_COFFER);
            add(StorageBlocks.OAK_COFFER);
            add(StorageBlocks.PINE_COFFER);
            add(StorageBlocks.SPRUCE_COFFER);
            add(StorageBlocks.WILLOW_COFFER);
            add(StorageBlocks.REINFORCED_CHEST);

            add(BlockRegistryME.AGED_WOOD_TRAPDOOR);
            add(BlockRegistryME.BLACK_WATTLE_TRAPDOOR);
            add(BlockRegistryME.DARK_WATTLE_TRAPDOOR);
            add(BlockRegistryME.GREEN_WATTLE_TRAPDOOR);
            add(BlockRegistryME.RED_WATTLE_TRAPDOOR);
            add(BlockRegistryME.WATTLE_TRAPDOOR);

            add(BlockRegistryME.TREATED_WOOD_ROPE_FENCE);

            add(SmithingBlocks.BELLOWS);

            add(DecorativeBlockRegistryME.ORCISH_DRUM);

            add(DecorativeBlockRegistryME.TREATED_WOOD_LADDER);
            add(DecorativeBlockRegistryME.TREATED_WOOD_STOOL);
            add(DecorativeBlockRegistryME.TREATED_WOOD_CHAIR);
            add(DecorativeBlockRegistryME.TREATED_WOOD_TABLE);
            add(DecorativeBlockRegistryME.TREATED_WOOD_BENCH);

            add(NatureBlockRegistryME.BROWN_BOLETE_BLOCK);
            add(NatureBlockRegistryME.CAVE_AMANITA_BLOCK);
            add(NatureBlockRegistryME.DEEP_FIRECAP_BLOCK);
            add(NatureBlockRegistryME.SKY_FIRECAP_BLOCK);
            add(NatureBlockRegistryME.YELLOW_AMANITA_BLOCK);

            add(NatureBlockRegistryME.AZALEA_FLOWER_GROWTH);
            add(NatureBlockRegistryME.DRY_GROWTH);
            add(NatureBlockRegistryME.FROZEN_GROWTH);
            add(NatureBlockRegistryME.GREEN_GROWTH);
            add(NatureBlockRegistryME.IVY_GROWTH);
            add(NatureBlockRegistryME.LILAC_FLOWER_GROWTH);
            add(NatureBlockRegistryME.PINK_FLOWER_GROWTH);
            add(NatureBlockRegistryME.RED_FLOWER_GROWTH);
            add(NatureBlockRegistryME.THORNY_GROWTH);
            add(NatureBlockRegistryME.WHITE_FLOWER_GROWTH);
            add(NatureBlockRegistryME.YELLOW_FLOWER_GROWTH);
        }
    };
}

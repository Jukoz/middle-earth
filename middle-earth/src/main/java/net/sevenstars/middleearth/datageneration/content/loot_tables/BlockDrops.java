package net.sevenstars.middleearth.datageneration.content.loot_tables;

import net.sevenstars.middleearth.features.inscription.InscriptionBlocks;

import net.sevenstars.middleearth.features.storage.StorageBlocks;

import net.sevenstars.middleearth.features.cooking.CookingBlocks;

import net.sevenstars.middleearth.common.registration.RegistrationLists;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;

import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.minecraft.block.Block;

import java.util.ArrayList;
import java.util.List;

public class BlockDrops {
    public static List<Block> blocks = RegistrationLists.DROPS;
    static {
        RegistrationLists.prepend(blocks, new ArrayList<Block>() {
        {
            add(DecorativeBlockRegistryME.CITRINE_BULLSEYE_LAMP);
            add(DecorativeBlockRegistryME.MIRDAIN_BEAM_LAMP);
            add(DecorativeBlockRegistryME.CRYSTAL_MIRROR);
            add(DecorativeBlockRegistryME.LIGHT_CONCENTRATOR);
            add(DecorativeBlockRegistryME.SILVER_LANTERN);
            add(DecorativeBlockRegistryME.WALL_SILVER_LANTERN);
            add(DecorativeBlockRegistryME.ELVEN_LANTERN);
            add(DecorativeBlockRegistryME.WALL_ELVEN_LANTERN);
            add(DecorativeBlockRegistryME.DWARVEN_LANTERN);
            add(DecorativeBlockRegistryME.WALL_DWARVEN_LANTERN);
            add(DecorativeBlockRegistryME.TREATED_STEEL_LANTERN);
            add(DecorativeBlockRegistryME.WALL_TREATED_STEEL_LANTERN);
            add(DecorativeBlockRegistryME.CRUDE_LANTERN);
            add(DecorativeBlockRegistryME.WALL_CRUDE_LANTERN);
            add(DecorativeBlockRegistryME.LEAD_LANTERN);
            add(DecorativeBlockRegistryME.WALL_LEAD_LANTERN);
            add(DecorativeBlockRegistryME.CRYSTAL_LAMP);
            add(DecorativeBlockRegistryME.WALL_CRYSTAL_LAMP);
            add(StorageBlocks.WOOD_PILE);
            add(DecorativeBlockRegistryME.ORCISH_DRUM);
            add(DecorativeBlockRegistryME.FIRE_OF_ORTHANC);
            add(DecorativeBlockRegistryME.TORCH_OF_ORTHANC);

            add(CookingBlocks.CERAMIC_PLATE);
            add(CookingBlocks.ROTTEN_PLATE);
            add(CookingBlocks.SILVER_PLATE);
            add(BlockRegistryME.TREATED_WOOD_ROPE_FENCE);

            add(DecorativeBlockRegistryME.TAPPER);

            add(DecorativeBlockRegistryME.BEAM_AGED_WOOD);
            add(DecorativeBlockRegistryME.BEAM_TREATED_WOOD);

            add(DecorativeBlockRegistryME.BROWN_JUG);
            add(DecorativeBlockRegistryME.GRAY_POT);
            add(DecorativeBlockRegistryME.LARGE_JUG);

            add(DecorativeBlockRegistryME.AMPHORA);
            add(DecorativeBlockRegistryME.BROWN_AMPHORA);
            add(DecorativeBlockRegistryME.GRAY_VASE);
            add(DecorativeBlockRegistryME.DWARVEN_VASE);

            add(DecorativeBlockRegistryME.BROWN_JAR);
            add(DecorativeBlockRegistryME.CLAY_JAR);
            add(DecorativeBlockRegistryME.GRAY_JAR);
            
            add(DecorativeBlockRegistryME.BROWN_FAT_POT);
            add(DecorativeBlockRegistryME.FAT_POT);
            add(DecorativeBlockRegistryME.GRAY_FAT_POT);
            add(DecorativeBlockRegistryME.POT_OF_GOLD);

            add(DecorativeBlockRegistryME.GOLDEN_CHALICE);

            add(DecorativeBlockRegistryME.OLD_SKULL);
            add(DecorativeBlockRegistryME.SKELETON);
            add(DecorativeBlockRegistryME.ORC_SKULL);
            add(DecorativeBlockRegistryME.ORC_SKELETON);

            add(DecorativeBlockRegistryME.CANDLE_HEAP);
            add(DecorativeBlockRegistryME.CANDLE_HOLDER);
            add(DecorativeBlockRegistryME.CERAMIC_LAMP);
            add(DecorativeBlockRegistryME.SMALL_BRONZE_CHANDELIER);
            add(DecorativeBlockRegistryME.SMALL_BRASS_CHANDELIER);
            add(DecorativeBlockRegistryME.BRONZE_CHANDELIER);
            add(DecorativeBlockRegistryME.BRASS_CHANDELIER);
            add(DecorativeBlockRegistryME.SMALL_CHANDELIER);
            add(DecorativeBlockRegistryME.CHANDELIER);

            add(DecorativeBlockRegistryME.SCONCE);
            add(DecorativeBlockRegistryME.WALL_SCONCE);

            add(DecorativeBlockRegistryME.GILDED_SCONCE);
            add(DecorativeBlockRegistryME.GILDED_WALL_SCONCE);

            add(DecorativeBlockRegistryME.ORCISH_SCONCE);
            add(DecorativeBlockRegistryME.ORCISH_WALL_SCONCE);

            add(DecorativeBlockRegistryME.ROPE);

            add(DecorativeBlockRegistryME.BRONZE_CHAIN);
            add(DecorativeBlockRegistryME.BRASS_CHAIN);
            add(DecorativeBlockRegistryME.BRONZE_BROAD_CHAIN);
            add(DecorativeBlockRegistryME.BRASS_BROAD_CHAIN);
            add(DecorativeBlockRegistryME.CRUDE_CHAIN);
            add(DecorativeBlockRegistryME.CRUDE_BROAD_CHAIN);
            add(DecorativeBlockRegistryME.SPIKY_CHAIN);

            add(DecorativeBlockRegistryME.BLUE_CUSHION);
            add(DecorativeBlockRegistryME.BROWN_CUSHION);
            add(DecorativeBlockRegistryME.DARK_BLUE_CUSHION);
            add(DecorativeBlockRegistryME.DARK_BROWN_CUSHION);
            add(DecorativeBlockRegistryME.DARK_GREEN_CUSHION);
            add(DecorativeBlockRegistryME.DARK_RED_CUSHION);
            add(DecorativeBlockRegistryME.GREEN_CUSHION);
            add(DecorativeBlockRegistryME.RED_CUSHION);

            add(DecorativeBlockRegistryME.SMALL_BLACK_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_BLUE_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_BROWN_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_BURNT_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_DARK_BLUE_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_DARK_BROWN_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_DARK_GREEN_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_DARK_RED_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_FANCY_BLUE_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_FANCY_GREEN_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_FANCY_RED_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_GRAY_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_GREEN_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_PURPLE_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_RED_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_ROTTEN_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_WHITE_CURTAIN);
            add(DecorativeBlockRegistryME.SMALL_YELLOW_CURTAIN);

            add(DecorativeBlockRegistryME.BLACK_CURTAIN);
            add(DecorativeBlockRegistryME.BLUE_CURTAIN);
            add(DecorativeBlockRegistryME.BROWN_CURTAIN);
            add(DecorativeBlockRegistryME.BURNT_CURTAIN);
            add(DecorativeBlockRegistryME.DARK_BLUE_CURTAIN);
            add(DecorativeBlockRegistryME.DARK_BROWN_CURTAIN);
            add(DecorativeBlockRegistryME.DARK_GREEN_CURTAIN);
            add(DecorativeBlockRegistryME.DARK_RED_CURTAIN);
            add(DecorativeBlockRegistryME.FANCY_BLUE_CURTAIN);
            add(DecorativeBlockRegistryME.FANCY_GREEN_CURTAIN);
            add(DecorativeBlockRegistryME.FANCY_RED_CURTAIN);
            add(DecorativeBlockRegistryME.GRAY_CURTAIN);
            add(DecorativeBlockRegistryME.GREEN_CURTAIN);
            add(DecorativeBlockRegistryME.PURPLE_CURTAIN);
            add(DecorativeBlockRegistryME.RED_CURTAIN);
            add(DecorativeBlockRegistryME.ROTTEN_CURTAIN);
            add(DecorativeBlockRegistryME.WHITE_CURTAIN);
            add(DecorativeBlockRegistryME.YELLOW_CURTAIN);

            add(NatureBlockRegistryME.BROWN_BOLETE);
            add(NatureBlockRegistryME.CAVE_AMANITA);
            add(NatureBlockRegistryME.DEEP_FIRECAP);
            add(NatureBlockRegistryME.GHOSTSHROOM);
            add(NatureBlockRegistryME.MORSEL);
            add(NatureBlockRegistryME.SKY_FIRECAP);
            add(NatureBlockRegistryME.TRUMPET_SHROOM);
            add(NatureBlockRegistryME.TUBESHRROM);
            add(NatureBlockRegistryME.VIOLET_CAPS);
            add(NatureBlockRegistryME.WHITE_MUSHROOM);
            add(NatureBlockRegistryME.YELLOW_AMANITA);

            add(NatureBlockRegistryME.WHITE_LEBETHRON_SAPLING);
            add(NatureBlockRegistryME.LEBETHRON_SAPLING);
            add(NatureBlockRegistryME.MAPLE_SAPLING);
            add(NatureBlockRegistryME.SILVER_MAPLE_SAPLING);
            add(NatureBlockRegistryME.WHITE_PALM_SAPLING);

            add(InscriptionBlocks.INSCRIPTION_TABLE);

            add(StorageBlocks.LARCH_COFFER);
            add(StorageBlocks.PINE_COFFER);
            add(StorageBlocks.SPRUCE_COFFER);
            add(StorageBlocks.FIR_COFFER);
            add(StorageBlocks.BEECH_COFFER);
            add(StorageBlocks.CHESTNUT_COFFER);
            add(StorageBlocks.OAK_COFFER);
            add(StorageBlocks.WILLOW_COFFER);
            add(StorageBlocks.REINFORCED_CHEST);

            add(DecorativeBlockRegistryME.STONE_LECTERN);
            add(DecorativeBlockRegistryME.CHISELED_DOLOMITE_BOOKSHELF);

            add(DecorativeBlockRegistryME.BIG_BRAZIER);
            add(DecorativeBlockRegistryME.SMALL_BRAZIER);
            add(DecorativeBlockRegistryME.GILDED_BIG_BRAZIER);
            add(DecorativeBlockRegistryME.GILDED_SMALL_BRAZIER);
            add(DecorativeBlockRegistryME.CHIMNEY);
            add(DecorativeBlockRegistryME.FIRE_BOWL);
            add(DecorativeBlockRegistryME.BONFIRE);

            add(DecorativeBlockRegistryME.WATERING_CAN);
            add(DecorativeBlockRegistryME.WOODEN_BUCKET);

            add(DecorativeBlockRegistryME.CRUDE_ROD);
            add(DecorativeBlockRegistryME.TREATED_STEEL_ROD);

            add(SmithingBlocks.STONE_ANVIL);
            add(SmithingBlocks.TREATED_ANVIL);
            add(SmithingBlocks.DWARVEN_TREATED_ANVIL);
            add(SmithingBlocks.ELVEN_TREATED_ANVIL);
            add(SmithingBlocks.ORCISH_TREATED_ANVIL);

            add(SmithingBlocks.BELLOWS);
            add(SmithingBlocks.QUENCHING_BARREL);

            add(DecorativeBlockRegistryME.TREATED_WOOD_LADDER);
            add(DecorativeBlockRegistryME.TREATED_WOOD_STOOL);
            add(DecorativeBlockRegistryME.TREATED_WOOD_CHAIR);
            add(DecorativeBlockRegistryME.TREATED_WOOD_TABLE);
            add(DecorativeBlockRegistryME.TREATED_WOOD_BENCH);

            add(DecorativeBlockRegistryME.GROUND_BOOK);
            add(DecorativeBlockRegistryME.DWARVEN_GROUND_BOOK);

            add(NatureBlockRegistryME.ELANOR);
            add(NatureBlockRegistryME.SEREGON);
            add(NatureBlockRegistryME.MALLOS);
            add(NatureBlockRegistryME.NIPHREDIL);
            add(NatureBlockRegistryME.SIMBELMYNE);
            add(NatureBlockRegistryME.YELLOW_FLOWER);

            add(NatureBlockRegistryME.LIGHT_BLUE_FLOWERS);
            add(NatureBlockRegistryME.MAGENTA_FLOWERS);
            add(NatureBlockRegistryME.ORANGE_FLOWERS);
            add(NatureBlockRegistryME.PINK_FLOWERS);
            add(NatureBlockRegistryME.PURPLE_FLOWERS);
            add(NatureBlockRegistryME.RED_FLOWERS);
            add(NatureBlockRegistryME.WHITE_FLOWERS);
            add(NatureBlockRegistryME.YELLOW_FLOWERS);

            add(NatureBlockRegistryME.BLUE_LAVENDER);
            add(NatureBlockRegistryME.LAVENDER);
            add(NatureBlockRegistryME.WHITE_LAVENDER);
            add(NatureBlockRegistryME.YELLOW_TROLLIUS);

            add(NatureBlockRegistryME.SMALL_LILY_PADS);
            add(NatureBlockRegistryME.SMALL_FLOWERING_LILY_PADS);
            add(NatureBlockRegistryME.LILY_PADS);
            add(NatureBlockRegistryME.FLOWERING_LILY_PADS);
            add(NatureBlockRegistryME.LARGE_LILY_PAD);
            add(NatureBlockRegistryME.LARGE_FLOWERING_LILY_PAD);

            add(NatureBlockRegistryME.DUCKWEED);

            add(NatureBlockRegistryME.FLOATING_ICE);

            add(DecorativeBlockRegistryME.ROPE_LADDER);

            add(StorageBlocks.THIN_BARREL);
            add(StorageBlocks.SMALL_CRATE);

            add(DecorativeBlockRegistryME.GOLDEN_CHALICE);

            add(DecorativeBlockRegistryME.ARKENSTONE);
            add(DecorativeBlockRegistryME.WALL_ARKENSTONE);

            add(DecorativeBlockRegistryME.REINFORCED_SCAFFOLDING);
        }
    });
    }
}

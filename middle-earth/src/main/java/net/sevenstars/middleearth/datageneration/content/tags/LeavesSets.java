package net.sevenstars.middleearth.datageneration.content.tags;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.minecraft.block.Block;
import net.sevenstars.middleearth.features.building.WoodBlockSetRegistryME;
import net.sevenstars.middleearth.features.building.sets.builders.WoodBlockSetBuilder;

import java.util.ArrayList;
import java.util.List;

public class LeavesSets {
    public static List<Block> leaves = new ArrayList<>() {
        {
            add(NatureBlockRegistryME.LEBETHRON_LEAVES);
            add(NatureBlockRegistryME.UMBRELLA_THORN_LEAVES);

            add(NatureBlockRegistryME.BERRY_HOLLY_LEAVES);
            add(NatureBlockRegistryME.CLOVE_BUD_LEAVES);
            add(NatureBlockRegistryME.NUTMEG_FRUIT_LEAVES);
            add(NatureBlockRegistryME.OLIVE_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.OLIVE_FRUIT_LEAVES);
            add(NatureBlockRegistryME.APPLE_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.APPLE_FRUIT_LEAVES);
            add(NatureBlockRegistryME.PEAR_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.PEAR_FRUIT_LEAVES);
            add(NatureBlockRegistryME.PLUM_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.PLUM_FRUIT_LEAVES);
            add(NatureBlockRegistryME.CHERRY_LEAVES);
            add(NatureBlockRegistryME.CHERRY_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.CHERRY_FRUIT_LEAVES);
            add(NatureBlockRegistryME.ALMOND_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.ALMOND_FRUIT_LEAVES);
            add(NatureBlockRegistryME.BAY_LAUREL_LEAVES);
            add(NatureBlockRegistryME.BAY_LAUREL_FRESH_LEAVES);
            add(NatureBlockRegistryME.DATE_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.DATE_FRUIT_LEAVES);
            add(NatureBlockRegistryME.FIG_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.FIG_FRUIT_LEAVES);
            add(NatureBlockRegistryME.LEMON_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.LEMON_FRUIT_LEAVES);
            add(NatureBlockRegistryME.POMEGRANATE_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.POMEGRANATE_FRUIT_LEAVES);
            add(NatureBlockRegistryME.APRICOT_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.APRICOT_FRUIT_LEAVES);
            add(NatureBlockRegistryME.WALNUT_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.WALNUT_FRUIT_LEAVES);
            add(NatureBlockRegistryME.MULBERRY_BLOSSOM_LEAVES);
            add(NatureBlockRegistryME.MULBERRY_FRUIT_LEAVES);

            add(NatureBlockRegistryME.DRY_LARCH_LEAVES);

            add(NatureBlockRegistryME.FLOWERING_MALLORN_LEAVES);

            add(NatureBlockRegistryME.ORANGE_MAPLE_LEAVES);
            add(NatureBlockRegistryME.RED_MAPLE_LEAVES);
            add(NatureBlockRegistryME.YELLOW_MAPLE_LEAVES);

            add(NatureBlockRegistryME.DRY_PINE_LEAVES);
        }
    };

    public static List<Block> grayscaleLeaves = new ArrayList<>() {
        {

        }
    };

    // The lists above only receive the wood set leaves during datagen
    public static List<Block> getWoodSetLeaves() {
        List<Block> woodSetLeaves = new ArrayList<>();
        for (WoodBlockSetBuilder set : WoodBlockSetRegistryME.woodSetsList) {
            if (set.leaves != null && !Registries.BLOCK.getId(set.leaves).getNamespace().equals("minecraft")) {
                woodSetLeaves.add(set.leaves);
            }
        }
        return woodSetLeaves;
    }

    public static List<Item> getItemLeaves() {
        ArrayList<Item> newList = new ArrayList<>();
        for (Block block : leaves) {
            newList.add(block.asItem());
        }
        for (Block block : grayscaleLeaves) {
            newList.add(block.asItem());
        }
        return newList;
    }
}

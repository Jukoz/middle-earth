package net.sevenstars.middleearth.features.wildlife;

import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FlowerBlock;
import net.minecraft.block.TallFlowerBlock;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.block.special.plants.CustomPlantBlock;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.features.cooking.berry.BerryBushBlock;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.List;

/**
 * Wild plants of the East, textured as recoloured vanilla plants. The two bushes have no items of their own: their fruit plants them, as with the cooking berries.
 */
public class EastPlants {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    // the steppe
    public static final Block FEATHER_GRASS = plant("feather_grass", TallPlantBlock::new, AbstractBlock.Settings.copy(Blocks.TALL_GRASS));
    public static final Block WORMWOOD = plant("wormwood", CustomPlantBlock::new, AbstractBlock.Settings.copy(Blocks.DANDELION).sounds(BlockSoundGroup.GRASS));
    public static final Block RED_STEPPE_TULIP = flower("red_steppe_tulip");
    public static final Block YELLOW_STEPPE_TULIP = flower("yellow_steppe_tulip");
    public static final Block STEPPE_PEONY = tallFlower("steppe_peony");
    public static final Block PASQUE_FLOWER = flower("pasque_flower");

    // rivers, meadows and Dale
    public static final Block GLADDEN = tallFlower("gladden");
    public static final Block MEADOWSWEET = tallFlower("meadowsweet");
    public static final Block PURPLE_LOOSESTRIFE = tallFlower("purple_loosestrife");
    public static final Block FIREWEED = tallFlower("fireweed");
    public static final Block DOG_ROSE_BUSH = bush("dog_rose_bush", s -> new BerryBushBlock(s, () -> EastPlants.ROSE_HIPS, true));

    // the Sea of Rhûn shores
    public static final Block SAMPHIRE = plant("samphire", SamphireBlock::new, AbstractBlock.Settings.copy(Blocks.DANDELION).sounds(BlockSoundGroup.WET_GRASS));
    public static final Block SEA_BUCKTHORN_BUSH = bush("sea_buckthorn_bush", s -> new ShoreBerryBushBlock(s, () -> EastPlants.SEA_BUCKTHORN_BERRIES, true));

    public static final Item ROSE_HIPS = FOOD.register("rose_hips", s -> new BlockItem(DOG_ROSE_BUSH, s),
            new Item.Settings().food(new FoodComponent(1, 0.6F, false)));
    public static final Item SEA_BUCKTHORN_BERRIES = FOOD.register("sea_buckthorn_berries", s -> new BlockItem(SEA_BUCKTHORN_BUSH, s),
            new Item.Settings().food(new FoodComponent(2, 0.4F, false)));

    public static final List<Block> CUTOUT = List.of(FEATHER_GRASS, WORMWOOD, RED_STEPPE_TULIP, YELLOW_STEPPE_TULIP, STEPPE_PEONY,
            PASQUE_FLOWER, GLADDEN, MEADOWSWEET, PURPLE_LOOSESTRIFE, FIREWEED, DOG_ROSE_BUSH, SAMPHIRE, SEA_BUCKTHORN_BUSH);

    static void register() {
        for (Block b : List.of(FEATHER_GRASS, WORMWOOD, SAMPHIRE)) CompostingChanceRegistry.INSTANCE.add(b, 0.3F);
        for (Block b : List.of(RED_STEPPE_TULIP, YELLOW_STEPPE_TULIP, PASQUE_FLOWER)) CompostingChanceRegistry.INSTANCE.add(b, 0.65F);
        for (Block b : List.of(STEPPE_PEONY, GLADDEN, MEADOWSWEET, PURPLE_LOOSESTRIFE, FIREWEED)) CompostingChanceRegistry.INSTANCE.add(b, 0.65F);
        CompostingChanceRegistry.INSTANCE.add(ROSE_HIPS, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(SEA_BUCKTHORN_BERRIES, 0.3F);
    }

    private static Block plant(String name, java.util.function.Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
        return NatureBlockRegistryME.registerBlock(name, factory, settings, true);
    }

    private static Block flower(String name) {
        return plant(name, s -> new FlowerBlock(StatusEffects.SATURATION, 0, s), AbstractBlock.Settings.copy(Blocks.DANDELION));
    }

    private static Block tallFlower(String name) {
        return plant(name, TallFlowerBlock::new, AbstractBlock.Settings.copy(Blocks.PEONY));
    }

    private static Block bush(String name, java.util.function.Function<AbstractBlock.Settings, Block> factory) {
        return NatureBlockRegistryME.registerBlock(name, factory, AbstractBlock.Settings.copy(Blocks.SWEET_BERRY_BUSH).ticksRandomly()
                .noCollision().breakInstantly().sounds(BlockSoundGroup.SWEET_BERRY_BUSH), false);
    }
}

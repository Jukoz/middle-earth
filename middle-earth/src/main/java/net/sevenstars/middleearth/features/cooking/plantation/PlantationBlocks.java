package net.sevenstars.middleearth.features.cooking.plantation;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;

public class PlantationBlocks {
    // tea takes a light frost, coffee none; planted from their own leaves and cherries
    public static final Block TEA_BUSH = bush("tea_bush", () -> PlantationItems.FRESH_TEA_LEAVES, -6f);
    public static final Block COFFEE_BUSH = bush("coffee_bush", () -> PlantationItems.COFFEE_CHERRIES, 5f);

    private static Block bush(String name, java.util.function.Supplier<net.minecraft.item.Item> fruit, float coldest) {
        return NatureBlockRegistryME.registerBlock(name, settings -> new HardyBushBlock(settings, fruit, coldest),
                AbstractBlock.Settings.copy(Blocks.SWEET_BERRY_BUSH).ticksRandomly().noCollision().breakInstantly().sounds(BlockSoundGroup.SWEET_BERRY_BUSH), false);
    }
}

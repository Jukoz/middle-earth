package net.sevenstars.middleearth.features.cooking.berry;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;

public class BerryBlocks {
    // the bushes have no items of their own: the berries plant them
    public static final Block RASPBERRY_BUSH = bush("raspberry_bush", false, () -> BerryItems.RASPBERRIES);
    public static final Block BLACKBERRY_BUSH = bush("blackberry_bush", true, () -> BerryItems.BLACKBERRIES);
    public static final Block BLUEBERRY_BUSH = bush("blueberry_bush", false, () -> BerryItems.BLUEBERRIES);
    public static final Block FIELD_MUSHROOM = NatureBlockRegistryME.registerBlock("field_mushroom", FieldMushroomBlock::new,
            AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM).luminance(state -> 0), true);

    private static Block bush(String name, boolean thorny, java.util.function.Supplier<net.minecraft.item.Item> fruit) {
        return NatureBlockRegistryME.registerBlock(name, settings -> new BerryBushBlock(settings, fruit, thorny),
                AbstractBlock.Settings.copy(Blocks.SWEET_BERRY_BUSH).ticksRandomly().noCollision().breakInstantly().sounds(BlockSoundGroup.SWEET_BERRY_BUSH), false);
    }
}

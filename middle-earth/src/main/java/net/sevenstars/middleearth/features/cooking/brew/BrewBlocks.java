package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.config.GameplayConfigME;

public class BrewBlocks {
    // keg sizes are fixed once blocks register, so the gameplay config is read early
    static {
        GameplayConfigME.load();
    }

    public static final Block KEG = BlockRegistrar.register("keg", settings -> new KegBlock(settings, GameplayConfigME.KEG_SERVINGS),
        AbstractBlock.Settings.copy(Blocks.BARREL).nonOpaque());

    public static final Block BIG_KEG = BlockRegistrar.register("big_keg", settings -> new BigKegBlock(settings, GameplayConfigME.BIG_KEG_SERVINGS),
        AbstractBlock.Settings.copy(Blocks.BARREL).nonOpaque());
    public static final Block BIG_KEG_PART = BlockRegistrar.register("big_keg_part", BigKegPartBlock::new,
        AbstractBlock.Settings.copy(Blocks.BARREL).nonOpaque().dropsNothing());

    // tankards, cups and bottles set down on a block top; no item of its own
    public static final Block SET_DRINKS = BlockRegistrar.register("set_drinks", SetDrinksBlock::new,
        AbstractBlock.Settings.create().strength(0.2F).nonOpaque().noCollision().sounds(BlockSoundGroup.WOOD).dropsNothing());

    public static final Block RED_GRAPE_BUSH = bush("red_grape_bush", () -> BrewItems.RED_GRAPES);
    public static final Block WHITE_GRAPE_BUSH = bush("white_grape_bush", () -> BrewItems.WHITE_GRAPES);

    private static Block bush(String name, java.util.function.Supplier<net.minecraft.item.Item> fruit) {
        return BlockRegistrar.register(name, settings -> new GrapeBushBlock(settings, fruit),
            AbstractBlock.Settings.copy(Blocks.SWEET_BERRY_BUSH).ticksRandomly().noCollision().breakInstantly().sounds(BlockSoundGroup.SWEET_BERRY_BUSH));
    }
}

package net.sevenstars.middleearth.features.crystals;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.AmethystClusterBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.sound.BlockSoundGroup;
import net.sevenstars.middleearth.block.special.gemstones.CustomBuddingGemBlock;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.tags.MineablePickaxe;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.List;

/** The luminous crystal blocks and the shard. Luminous Izheraban and the crystal block both grow buds; the block at half the rate. */
public class LuminousBlocks {
    public static final Block LUMINOUS_CRYSTAL_CLUSTER = nature("luminous_crystal_cluster",
            s -> new AmethystClusterBlock(7, 3, s), AbstractBlock.Settings.copy(Blocks.AMETHYST_CLUSTER).luminance(state -> 10));
    public static final Block LARGE_LUMINOUS_BUD = nature("large_luminous_bud",
            s -> new AmethystClusterBlock(5, 3, s), AbstractBlock.Settings.copy(Blocks.LARGE_AMETHYST_BUD).luminance(state -> 7));
    public static final Block MEDIUM_LUMINOUS_BUD = nature("medium_luminous_bud",
            s -> new AmethystClusterBlock(4, 3, s), AbstractBlock.Settings.copy(Blocks.MEDIUM_AMETHYST_BUD).luminance(state -> 5));
    public static final Block SMALL_LUMINOUS_BUD = nature("small_luminous_bud",
            s -> new AmethystClusterBlock(3, 4, s), AbstractBlock.Settings.copy(Blocks.SMALL_AMETHYST_BUD).luminance(state -> 3));

    static final List<Block> GROWTH = List.of(SMALL_LUMINOUS_BUD, MEDIUM_LUMINOUS_BUD, LARGE_LUMINOUS_BUD, LUMINOUS_CRYSTAL_CLUSTER);

    public static final Block LUMINOUS_IZHERABAN = nature("luminous_izheraban",
            s -> new CustomBuddingGemBlock(s, GROWTH), AbstractBlock.Settings.copy(Blocks.BUDDING_AMETHYST).luminance(state -> 4));
    public static final Block LUMINOUS_CRYSTAL_BLOCK = nature("luminous_crystal_block",
            LuminousCrystalBlock::new, AbstractBlock.Settings.copy(Blocks.AMETHYST_BLOCK).luminance(state -> 12).ticksRandomly());

    public static final Block CRYSTAL_BRAZIER = BlockRegistrar.registerWithItem("crystal_brazier", CrystalBrazierBlock::new,
            AbstractBlock.Settings.create().strength(1.5F).sounds(BlockSoundGroup.LANTERN).luminance(state -> 15).nonOpaque().requiresTool(),
            new Item.Settings(), ItemGroupsME.DECORATIVES_BLOCKS_CONTENT);

    public static final Item LUMINOUS_SHARD = ItemRegistrar.register("luminous_shard", Item::new, new Item.Settings(), ItemGroupsME.RESOURCES_CONTENTS);

    static {
        MineablePickaxe.blocks.addAll(List.of(LUMINOUS_CRYSTAL_CLUSTER, LARGE_LUMINOUS_BUD, MEDIUM_LUMINOUS_BUD, SMALL_LUMINOUS_BUD,
                LUMINOUS_IZHERABAN, LUMINOUS_CRYSTAL_BLOCK, CRYSTAL_BRAZIER));
    }

    private static Block nature(String name, java.util.function.Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
        return BlockRegistrar.registerWithItem(name, factory, settings, new Item.Settings(), ItemGroupsME.NATURE_BLOCKS_CONTENTS);
    }
}

package net.sevenstars.middleearth.features.npcs;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.Item;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.features.npcs.settlement.MarkerBlock;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

public class NpcBlocks {
    public static final Block STRUCTURE_MARKER = BlockRegistrar.registerWithItem("structure_marker",
            MarkerBlock::new, AbstractBlock.Settings.create().replaceable().noCollision().dropsNothing().nonOpaque()
                    .strength(-1.0F, 3600000.0F).pistonBehavior(PistonBehavior.BLOCK), new Item.Settings(), ItemGroupsME.DECORATIVES_BLOCKS_CONTENT);
}

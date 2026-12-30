package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.features.building.sets.builders.StoneBlockSetBuilder;

import java.util.HashMap;
import java.util.Map;

public class Chiseling {
    private static final Map<Block, Block> SMOOTH_STONES = getSmoothStones();

    // Loot tables only know silk touch
    public static ItemStack withSilkTouch(World world, ItemStack tool) {
        ItemStack silkTouchTool = tool.copy();
        silkTouchTool.addEnchantment(world.getRegistryManager().getEntryOrThrow(Enchantments.SILK_TOUCH), 1);
        return silkTouchTool;
    }

    public static BlockState smooth(BlockState state) {
        Block smooth = SMOOTH_STONES.get(state.getBlock());
        return smooth == null ? state : smooth.getDefaultState();
    }

    private static Map<Block, Block> getSmoothStones() {
        Map<Block, Block> stones = new HashMap<>();
        stones.put(Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE);
        stones.put(Blocks.RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE);
        for (StoneBlockSetBuilder set : StoneBlockSetRegistryME.stoneSetsList) {
            if (set.baseBlocks != null && set.smoothBlocks != null) {
                stones.put(set.baseBlocks.base(), set.smoothBlocks.base());
            }
        }
        return stones;
    }
}

package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.features.building.sets.builders.StoneBlockSetBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Chiseling {
    private static final Map<Block, Block> SMOOTH_STONES = getSmoothStones();

    public static BlockState smooth(BlockState state) {
        Block smooth = SMOOTH_STONES.get(state.getBlock());
        return smooth == null ? state : smooth.getDefaultState();
    }

    // This is on purpose because the enchantment is mostly for getting these blocks, there is no reason to make it take a long time
    public static void applyFortune(ServerWorld world, ItemStack tool, List<ItemStack> drops) {
        int fortune = EnchantmentsME.getLevel(world, Enchantments.FORTUNE, tool);
        for (ItemStack drop : drops) {
            // Same odds as fortune on ores
            drop.setCount(drop.getCount() * Math.max(1, world.random.nextInt(fortune + 2)));
        }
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

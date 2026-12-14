package net.sevenstars.middleearth.features.npcs.settlement;

import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

// Clicks are handled in TagWand. Like the debug stick, it never breaks what it is used on
public class TagWandItem extends Item {
    public TagWandItem(Settings settings) {
        super(settings);
    }

    @Override
    public boolean canMine(ItemStack stack, BlockState state, World world, BlockPos pos, LivingEntity miner) {
        return false;
    }
}

package net.sevenstars.middleearth.features.wildlife;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.sevenstars.middleearth.features.cooking.berry.BerryBushBlock;

import java.util.function.Supplier;

/** A berry bush that also roots in shore sand and river gravel (sea buckthorn). */
public class ShoreBerryBushBlock extends BerryBushBlock {
    public ShoreBerryBushBlock(Settings settings, Supplier<Item> fruit, boolean thorny) {
        super(settings, fruit, thorny);
    }

    static boolean isShoreGround(BlockState floor) {
        return floor.isIn(BlockTags.DIRT) || floor.isIn(BlockTags.SAND) || floor.isOf(Blocks.GRAVEL);
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return isShoreGround(floor) || super.canPlantOnTop(floor, world, pos);
    }
}

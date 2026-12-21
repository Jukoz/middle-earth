package net.sevenstars.middleearth.features.cooking.plantation;

import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import net.sevenstars.middleearth.common.weather.Climate;
import net.sevenstars.middleearth.features.cooking.berry.BerryBushBlock;

import java.util.function.Supplier;

/** A berry-style bush that only takes root where the coldest month's mean (°C) stays at or above its hardiness. */
public class HardyBushBlock extends BerryBushBlock {
    private final float coldest;

    public HardyBushBlock(Settings settings, Supplier<Item> fruit, float coldest) {
        super(settings, fruit, false);
        this.coldest = coldest;
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return super.canPlaceAt(state, world, pos) && Climate.coldestMonth(pos.getX(), pos.getY(), pos.getZ()) >= coldest;
    }
}

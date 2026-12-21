package net.sevenstars.middleearth.features.cooking.herb;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;

/** A garden herb, grown from its seeds in four stages. */
public class HerbCropBlock extends CropBlock {
    public static final IntProperty AGE = Properties.AGE_3;
    private final Herb herb;

    public HerbCropBlock(Settings settings, Herb herb) {
        super(settings);
        this.herb = herb;
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        return HerbItems.SEEDS.get(herb);
    }

    @Override
    public IntProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return 3;
    }

    // one stage per bone meal, so four stages are not ripe at once
    @Override
    protected int getGrowthAmount(net.minecraft.world.World world) {
        return 1;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }
}

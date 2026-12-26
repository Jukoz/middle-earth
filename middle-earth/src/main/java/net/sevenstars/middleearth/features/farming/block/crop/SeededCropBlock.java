package net.sevenstars.middleearth.features.farming.block.crop;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;

import java.util.function.Supplier;

public class SeededCropBlock extends CropBlock {
    private final Supplier<ItemConvertible> seeds;

    // A supplier because the item may not be registered yet
    public SeededCropBlock(Supplier<ItemConvertible> seeds, Settings settings) {
        super(settings);
        this.seeds = seeds;
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        return this.seeds.get();
    }

    // Runs before the constructor is done, so an override can't read its own fields
    @Override
    public IntProperty getAgeProperty() {
        return Properties.AGE_3;
    }

    @Override
    public int getMaxAge() {
        return 3;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(this.getAgeProperty());
    }
}

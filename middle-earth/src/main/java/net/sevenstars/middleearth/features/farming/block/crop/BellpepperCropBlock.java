package net.sevenstars.middleearth.features.farming.block.crop;

import net.minecraft.item.ItemConvertible;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;

import java.util.function.Supplier;

public class BellpepperCropBlock extends SeededCropBlock {
    public BellpepperCropBlock(Supplier<ItemConvertible> seeds, Settings settings) {
        super(seeds, settings);
    }

    @Override
    public IntProperty getAgeProperty() {
        return Properties.AGE_4;
    }

    @Override
    public int getMaxAge() {
        return 4;
    }
}

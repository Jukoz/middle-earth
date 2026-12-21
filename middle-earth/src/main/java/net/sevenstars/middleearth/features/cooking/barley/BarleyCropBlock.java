package net.sevenstars.middleearth.features.cooking.barley;

import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;

/** Barley in the field: eight stages like wheat, sown from barley seeds. */
public class BarleyCropBlock extends CropBlock {
    public BarleyCropBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        return BarleyItems.BARLEY_SEEDS;
    }
}

package net.sevenstars.middleearth.features.cooking.lembas;

import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;

/** Yavanna's corn in the field: eight stages like wheat, sown from lembas grain seeds. */
public class LembasGrainCropBlock extends CropBlock {
    public LembasGrainCropBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        return LembasItems.LEMBAS_GRAIN_SEEDS;
    }
}

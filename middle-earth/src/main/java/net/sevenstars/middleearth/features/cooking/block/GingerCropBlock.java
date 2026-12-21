package net.sevenstars.middleearth.features.cooking.block;

import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemConvertible;
import net.sevenstars.middleearth.features.cooking.CookingItems;

/** Ginger, planted from its own root like a potato. */
public class GingerCropBlock extends CropBlock {
    public GingerCropBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        return CookingItems.GINGER;
    }
}

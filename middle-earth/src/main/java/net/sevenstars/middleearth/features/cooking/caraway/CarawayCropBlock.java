package net.sevenstars.middleearth.features.cooking.caraway;

import net.minecraft.block.BeetrootsBlock;
import net.minecraft.item.ItemConvertible;

/** Caraway in the field: four stages like beetroot, sown from and harvested for caraway seeds. */
public class CarawayCropBlock extends BeetrootsBlock {
    public CarawayCropBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        return CarawayItems.CARAWAY_SEEDS;
    }
}

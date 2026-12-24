package net.sevenstars.middleearth.features.drinks;

import net.minecraft.block.BeetrootsBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;

import java.util.function.Supplier;

/** Millet and cardamom in the field: four stages like beetroot, sown from and harvested for the same item. */
public class GrainCropBlock extends BeetrootsBlock {
    private final Supplier<Item> seed;

    public GrainCropBlock(Settings settings, Supplier<Item> seed) {
        super(settings);
        this.seed = seed;
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        return seed.get();
    }
}

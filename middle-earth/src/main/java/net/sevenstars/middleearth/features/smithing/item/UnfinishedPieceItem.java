package net.sevenstars.middleearth.features.smithing.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;

/**
 * Metal partway through shaping on an anvil. It is good for nothing until finished there, so a few strikes can't
 * turn a raw lump into a usable ingot. Named after what it will become.
 */
public class UnfinishedPieceItem extends Item {
    public UnfinishedPieceItem(Settings settings) {
        super(settings);
    }

    // shaping progress shows as the item bar, the way the old durability trick did
    @Override
    public boolean isItemBarVisible(ItemStack stack) {
        return stack.contains(DataComponentTypesME.SHAPING_PROGRESS);
    }

    @Override
    public int getItemBarStep(ItemStack stack) {
        ShapingProgressComponent progress = stack.get(DataComponentTypesME.SHAPING_PROGRESS);
        return progress == null ? 0 : Math.round(13F * progress.fraction());
    }

    @Override
    public int getItemBarColor(ItemStack stack) {
        ShapingProgressComponent progress = stack.get(DataComponentTypesME.SHAPING_PROGRESS);
        float f = progress == null ? 0F : progress.fraction();
        return MathHelper.hsvToRgb(f / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public Text getName(ItemStack stack) {
        ShapingProgressComponent progress = stack.get(DataComponentTypesME.SHAPING_PROGRESS);
        if (progress == null || progress.target().isEmpty()) return super.getName(stack);
        return Text.translatable("item." + MiddleEarth.MOD_ID + ".unfinished_piece.of", progress.target().getItem().getName());
    }
}

package net.sevenstars.middleearth.features.cooking.cheese;

import net.minecraft.block.Block;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.features.cooking.brew.Brew;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;

import java.util.function.Consumer;

/** A whole wheel of one cheese, carried or set down on a block top. "Wheel of Shire Cheese". */
public class CheeseWheelItem extends BlockItem {
    public CheeseWheelItem(Block block, Settings settings) {
        super(block, settings);
    }

    @Override
    public Text getName(ItemStack stack) {
        BrewContents cheese = Cheese.of(stack);
        return cheese == null ? Text.translatable(getTranslationKey()) : Text.translatable(getTranslationKey() + ".of", Brew.name(cheese.brew()));
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent display, Consumer<Text> tooltip, TooltipType type) {
        CheeseWedgeItem.tooltip(stack, tooltip);
    }
}

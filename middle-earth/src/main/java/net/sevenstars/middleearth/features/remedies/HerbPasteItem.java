package net.sevenstars.middleearth.features.remedies;

import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/** Herbs ground together in a mortar; bound up with fabric it makes poultices that carry the same herbs. */
public class HerbPasteItem extends Item {
    public HerbPasteItem(Settings settings) {
        super(settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent, Consumer<Text> tooltip, TooltipType type) {
        RemedyItem.describe(stack, tooltip);
    }
}

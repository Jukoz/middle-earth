package net.sevenstars.middleearth.features.cooking.pot;

import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.sevenstars.middleearth.item.DataComponentTypesME;

import java.util.List;
import java.util.function.Consumer;

/** A plain stew from a cooking pot; its tooltip lists what went into it. */
public class StewItem extends Item {
    public StewItem(Settings settings) {
        super(settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent display, Consumer<Text> tooltip, TooltipType type) {
        List<Item> in = stack.get(DataComponentTypesME.STEW_INGREDIENTS);
        if (in == null || in.isEmpty()) return;
        tooltip.accept(Text.translatable("tooltip.middle-earth.stew.made_with").formatted(Formatting.GRAY));
        for (Item item : in) tooltip.accept(Text.literal(" ").append(item.getName()).formatted(Formatting.DARK_GRAY));
    }
}

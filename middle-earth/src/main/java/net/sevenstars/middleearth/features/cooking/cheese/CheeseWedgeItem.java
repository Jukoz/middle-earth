package net.sevenstars.middleearth.features.cooking.cheese;

import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.brew.Brew;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;

import java.util.function.Consumer;

/** A wedge cut from a wheel: the food. "Wedge of Shire Cheese". */
public class CheeseWedgeItem extends Item {
    private static final String[] GRADES = {"young", "fine", "aged"};

    public CheeseWedgeItem(Settings settings) {
        super(settings);
    }

    @Override
    public Text getName(ItemStack stack) {
        BrewContents cheese = Cheese.of(stack);
        return cheese == null ? Text.translatable(getTranslationKey()) : Text.translatable(getTranslationKey() + ".of", Brew.name(cheese.brew()));
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent display, Consumer<Text> tooltip, TooltipType type) {
        tooltip(stack, tooltip);
    }

    static void tooltip(ItemStack stack, Consumer<Text> tooltip) {
        BrewContents cheese = Cheese.of(stack);
        if (cheese == null) return;
        cheese.appendTooltip(tooltip);
        tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".cheese.grade." + GRADES[BrewContents.grade(cheese.age())]).formatted(Formatting.DARK_AQUA));
    }
}

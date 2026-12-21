package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.block.Block;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;

import java.util.function.Consumer;

/** A keg carried with its brew still inside: its tooltip names the drink, how much is left, and whether it ages. */
public class KegItem extends BlockItem {
    public KegItem(Block block, Settings settings) {
        super(block, settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent display, Consumer<Text> tooltip, TooltipType type) {
        Identifier wood = stack.get(Dorwinion.KEG_WOOD);
        if (wood != null) tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".keg.wood." + wood.getPath()).formatted(Formatting.GRAY));
        KegContents contents = stack.get(DataComponentTypesME.KEG_CONTENTS);
        if (contents == null) return;
        String key = "tooltip." + MiddleEarth.MOD_ID + ".keg.";
        // no clock here: an aging keg is named as its wine will be once aged, a fermenting one as it stands
        Text drink = contents.name().<Text>map(Text::literal).orElseGet(() -> contents.drink(contents.aging() ? contents.agingSince() + (long) Dorwinion.sparklingDays() * KegContents.DAY : 0).drinkName());
        tooltip.accept(Text.translatable(key + (contents.aging() ? "aging" : "fermenting"), drink, contents.servings()).formatted(Formatting.GOLD));
        contents.artisan().ifPresent(a -> tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".brew.artisan", a).formatted(Formatting.GRAY)));
    }
}

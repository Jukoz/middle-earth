package net.sevenstars.middleearth.features.boardgames;

import net.minecraft.block.Block;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.function.Consumer;

/** A placeable game board or mat, with a short line on how to play it. */
public class BoardGameItem extends BlockItem {
    private final String hint;

    public BoardGameItem(Block block, Settings settings, String hint) {
        super(block, settings);
        this.hint = hint;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent display,
                              Consumer<Text> textConsumer, TooltipType type) {
        super.appendTooltip(stack, context, display, textConsumer, type);
        textConsumer.accept(Text.translatable(hint).formatted(Formatting.GRAY));
    }
}

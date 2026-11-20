package net.sevenstars.middleearth.item.items.rings;

import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.registries.content.rings.RingLorePageRegistry;
import net.sevenstars.middleearth.registries.content.rings.RingLoreTomeRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingLorePage;

import java.util.function.Consumer;

/** A lost page of ring lore, bound into its Ring Lore Tome by clicking it onto the tome in the inventory. */
public class LorePageItem extends Item {
    public LorePageItem(Settings settings) {
        super(settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, displayComponent, tooltip, type);
        RegistryKey<RingLorePage> key = stack.get(DataComponentTypesME.LORE_PAGE);
        if (key == null) {
            return;
        }
        tooltip.accept(Text.translatable(RingLorePageRegistry.translationKey(key)).formatted(Formatting.GOLD));
        RingLorePageRegistry.get(context.getRegistryLookup(), key)
                .flatMap(page -> RingLoreTomeRegistry.get(context.getRegistryLookup(), page.tome()))
                .ifPresent(tome -> tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".lore_page.belongs",
                        tome.title()).formatted(Formatting.GRAY)));
        tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".lore_page.bind").formatted(Formatting.DARK_GRAY));
    }

    public static ItemStack of(Item item, RegistryKey<RingLorePage> page) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponentTypesME.LORE_PAGE, page);
        return stack;
    }
}

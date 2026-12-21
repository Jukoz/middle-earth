package net.sevenstars.middleearth.item.items.rings;

import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.InscriptionScrollDataComponent;
import net.sevenstars.middleearth.registries.content.rings.RingWordRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingWord;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Consumer;

/** An inscription scroll carrying one word; a blank scroll gets a word of its tier the first time it is held. */
public class InscriptionScrollItem extends Item {
    public InscriptionScrollItem(Settings settings) {
        super(settings);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerWorld world, Entity entity, @Nullable EquipmentSlot slot) {
        InscriptionScrollDataComponent scroll = stack.get(DataComponentTypesME.INSCRIPTION_SCROLL);
        if (scroll != null && scroll.unread()) {
            RingLore.pickWord(world.getRandom(), world.getRegistryManager(), null, null, scroll.tier())
                    .ifPresent(picked -> stack.set(DataComponentTypesME.INSCRIPTION_SCROLL, picked));
        }
    }

    @Override
    public Text getName(ItemStack stack) {
        InscriptionScrollDataComponent scroll = stack.get(DataComponentTypesME.INSCRIPTION_SCROLL);
        if (scroll == null) {
            return super.getName(stack);
        }
        return Text.translatable("item." + MiddleEarth.MOD_ID + ".inscription_scroll.tiered",
                Text.translatable(scroll.tier().translationKey())).formatted(scroll.tier().color());
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, displayComponent, tooltip, type);
        InscriptionScrollDataComponent scroll = stack.get(DataComponentTypesME.INSCRIPTION_SCROLL);
        if (scroll == null) {
            return;
        }
        if (scroll.unread()) {
            tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".inscription_scroll.unread")
                    .formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
            return;
        }
        RegistryKey<RingWord> key = scroll.word().get();
        MutableText word = Text.translatable(RingWordRegistry.translationKey(key));
        RingWordRegistry.get(context.getRegistryLookup(), key)
                .ifPresent(found -> word.styled(style -> style.withColor(found.rarity().color())));
        tooltip.accept(Text.literal(" • ").formatted(Formatting.DARK_GRAY).append(word));
    }

    public static ItemStack of(Item item, InscriptionScrollDataComponent scroll) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponentTypesME.INSCRIPTION_SCROLL, scroll);
        return stack;
    }

    public static Optional<RegistryKey<RingWord>> word(ItemStack stack) {
        InscriptionScrollDataComponent scroll = stack.get(DataComponentTypesME.INSCRIPTION_SCROLL);
        return scroll == null ? Optional.empty() : scroll.word();
    }
}

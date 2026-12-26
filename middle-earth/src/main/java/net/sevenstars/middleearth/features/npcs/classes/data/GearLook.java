package net.sevenstars.middleearth.features.npcs.classes.data;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.BackAttachmentDataComponent;
import net.sevenstars.middleearth.item.dataComponents.HelmetAttachmentDataComponent;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsStatesME;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

// A way a gear item can look, given along with the item. Every colour or hood state it names becomes its own stack
public interface GearLook {
    List<Integer> UNDYED = List.of(DyedColorComponent.DEFAULT_COLOR);
    // The leather colour the orcs share
    int ORC_DARK_BROWN = 0x4a3c34;

    List<ItemStack> variants(ItemStack stack);

    static GearLook color(int color) {
        return colors(List.of(color));
    }

    static GearLook colors(List<Integer> colors) {
        return each(colors, (stack, color) -> stack.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(color)));
    }

    static GearLook cape(BackAttachmentsME kind) {
        return cape(kind, UNDYED);
    }

    static GearLook cape(BackAttachmentsME kind, int color) {
        return cape(kind, List.of(color));
    }

    static GearLook cape(BackAttachmentsME kind, List<Integer> colors) {
        return each(colors, (stack, color) -> stack.set(DataComponentTypesME.BACK_ATTACHMENT_DATA, new BackAttachmentDataComponent(kind, color)));
    }

    // Up and down both, unless the hood only has one state
    static GearLook hood(HelmetAttachmentsME kind) {
        return hood(kind, List.of(false, true), UNDYED);
    }

    static GearLook hood(HelmetAttachmentsME kind, List<Integer> colors) {
        return hood(kind, List.of(false, true), colors);
    }

    static GearLook hoodDown(HelmetAttachmentsME kind) {
        return hood(kind, List.of(true), UNDYED);
    }

    static GearLook hoodUp(HelmetAttachmentsME kind) {
        return hood(kind, List.of(false), UNDYED);
    }

    private static GearLook hood(HelmetAttachmentsME kind, List<Boolean> states, List<Integer> colors) {
        // A hood with a fixed state ignores what was asked for
        HelmetAttachmentsStatesME fixed = kind.getConstantState();
        if(fixed != null)
            states = List.of(fixed == HelmetAttachmentsStatesME.DOWN);
        List<HelmetAttachmentDataComponent> hoods = new ArrayList<>();
        for(boolean down : states) {
            for(int color : colors)
                hoods.add(new HelmetAttachmentDataComponent(down, kind, color));
        }
        return each(hoods, (stack, hood) -> stack.set(DataComponentTypesME.HELMET_ATTACHMENT_DATA, hood));
    }

    // One copy of the stack for every option
    private static <T> GearLook each(List<T> options, BiConsumer<ItemStack, T> change) {
        if(options.isEmpty())
            throw new IllegalArgumentException("A gear look needs at least one colour or state");
        return stack -> {
            List<ItemStack> variants = new ArrayList<>();
            for(T option : options) {
                ItemStack copy = stack.copy();
                change.accept(copy, option);
                variants.add(copy);
            }
            return variants;
        };
    }
}

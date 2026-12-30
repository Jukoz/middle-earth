package net.sevenstars.middleearth.item.utils;

import net.minecraft.component.ComponentMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.item.DataComponentTypesME;

// Rules for artefacts at their last point of durability
public class ArtefactDurability {
    public static final AttributeModifiersComponent BROKEN_MODIFIERS = AttributeModifiersComponent.builder()
            .add(EntityAttributes.ATTACK_SPEED, new EntityAttributeModifier(Item.BASE_ATTACK_SPEED_MODIFIER_ID,
                    -3.0f, EntityAttributeModifier.Operation.ADD_VALUE), AttributeModifierSlot.MAINHAND)
            .build();

    public static boolean survivesBreaking(ItemStack stack) {
        return stack.contains(DataComponentTypesME.SURVIVES_BREAKING);
    }

    public static boolean isBroken(ItemStack stack) {
        return survivesBreaking(stack) && stack.willBreakNextUse();
    }

    // 1.1.0 and older took these off a broken artefact for good
    public static void restoreLostComponents(ItemStack stack) {
        if (!survivesBreaking(stack) || stack.contains(DataComponentTypes.WEAPON)) return;

        ComponentMap defaults = stack.getDefaultComponents();
        stack.copy(DataComponentTypes.WEAPON, defaults);
        stack.copy(DataComponentTypes.ATTRIBUTE_MODIFIERS, defaults);
    }
}

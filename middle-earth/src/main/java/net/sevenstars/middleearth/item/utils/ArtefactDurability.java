package net.sevenstars.middleearth.item.utils;

import net.minecraft.component.ComponentMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.item.DataComponentTypesME;

// Rules for artefacts at their last point of durability
public class ArtefactDurability {
    private static final double BROKEN_ATTACK_SPEED = -3.0;

    public static boolean survivesBreaking(ItemStack stack) {
        return stack.contains(DataComponentTypesME.SURVIVES_BREAKING);
    }

    public static boolean isBroken(ItemStack stack) {
        return survivesBreaking(stack) && stack.willBreakNextUse();
    }

    public static AttributeModifiersComponent getBrokenModifiers(AttributeModifiersComponent modifiers) {
        // Spears can be slower than this when whole
        double attackSpeed = Math.min(BROKEN_ATTACK_SPEED, modifiers.applyOperations(EntityAttributes.ATTACK_SPEED, 0, EquipmentSlot.MAINHAND));
        return ItemSettingsME.createAttackSpeedModifiers(attackSpeed);
    }

    // 1.1.0 and older took these off a broken artefact for good, delete once those worlds no longer matter
    public static void restoreLostComponents(ItemStack stack) {
        if (!survivesBreaking(stack) || stack.contains(DataComponentTypes.WEAPON)) return;

        ComponentMap defaults = stack.getDefaultComponents();
        stack.copy(DataComponentTypes.WEAPON, defaults);
        stack.copy(DataComponentTypes.ATTRIBUTE_MODIFIERS, defaults);
    }
}

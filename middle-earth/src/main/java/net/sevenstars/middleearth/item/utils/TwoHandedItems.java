package net.sevenstars.middleearth.item.utils;

import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.item.items.shields.CustomSiegeShieldItem;
import net.sevenstars.middleearth.item.items.weapons.ReachWeaponItem;
import net.sevenstars.middleearth.item.items.weapons.ranged.CustomLongbowWeaponItem;

public class TwoHandedItems {
    public static boolean isTwoHanded(ItemStack stack) {
        if(stack == null) return false;
        Item item = stack.getItem();
        return (item instanceof ReachWeaponItem reachWeapon && reachWeapon.type.twoHanded)
                || item instanceof CustomSiegeShieldItem
                || item instanceof CustomLongbowWeaponItem;
    }

    // The item stays in the off hand, but it can't be used and isn't drawn
    public static boolean isOffHandBlocked(LivingEntity entity) {
        return isTwoHanded(entity.getMainHandStack()) || isTwoHanded(entity.getOffHandStack());
    }
}

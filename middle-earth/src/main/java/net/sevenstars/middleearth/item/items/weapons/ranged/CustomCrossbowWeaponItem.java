package net.sevenstars.middleearth.item.items.weapons.ranged;

import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.WeaponTypeDataComponent;
import net.sevenstars.middleearth.item.utils.RangedWeaponTypesME;

import java.util.function.Predicate;

public class CustomCrossbowWeaponItem extends CrossbowItem {
    public RangedWeaponTypesME type;

    public CustomCrossbowWeaponItem(RangedWeaponTypesME type, Item.Settings settings) {
        super(settings.maxDamage(type.durability)
                .component(DataComponentTypesME.WEAPON_TYPE_DATA, new WeaponTypeDataComponent(type.name)));
        this.type = type;
    }

    public Predicate<ItemStack> getHeldProjectiles() {
        return BOW_PROJECTILES;
    }

    public Predicate<ItemStack> getProjectiles() {
        return BOW_PROJECTILES;
    }
}

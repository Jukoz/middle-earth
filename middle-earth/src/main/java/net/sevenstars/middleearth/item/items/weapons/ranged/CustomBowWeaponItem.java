package net.sevenstars.middleearth.item.items.weapons.ranged;

import net.minecraft.item.BowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.WeaponTypeDataComponent;
import net.sevenstars.middleearth.item.utils.RangedWeaponTypesME;

import java.util.function.Predicate;

public class CustomBowWeaponItem extends BowItem {
    public RangedWeaponTypesME type;

    public CustomBowWeaponItem(RangedWeaponTypesME type, Item.Settings settings) {
        super(settings.maxDamage(type.durability)
                .component(DataComponentTypesME.WEAPON_TYPE_DATA, new WeaponTypeDataComponent(type.name)));
        this.type = type;
    }

    public Predicate<ItemStack> getProjectiles() {
        return BOW_PROJECTILES;
    }
}

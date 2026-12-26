package net.sevenstars.middleearth.item.items.weapons;

import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ToolMaterial;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.WeaponTypeDataComponent;
import net.sevenstars.middleearth.item.utils.WeaponTypesME;

public class CustomAxeWeaponItem extends AxeItem {

    public CustomAxeWeaponItem(ToolMaterial toolMaterial, Item.Settings settings) {
        super(toolMaterial, WeaponTypesME.AXE.attack, WeaponTypesME.AXE.attackSpeed, settings.axe(toolMaterial, WeaponTypesME.AXE.attack, WeaponTypesME.AXE.attackSpeed)
                .component(DataComponentTypesME.WEAPON_TYPE_DATA, new WeaponTypeDataComponent(WeaponTypesME.AXE.name)));
    }
}

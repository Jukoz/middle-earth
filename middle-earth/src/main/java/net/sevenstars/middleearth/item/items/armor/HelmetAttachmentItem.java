package net.sevenstars.middleearth.item.items.armor;

import net.minecraft.item.Item;
import net.minecraft.item.equipment.EquipmentType;
import net.sevenstars.middleearth.item.utils.armor.ExtendedArmorMaterial;

public class HelmetAttachmentItem extends Item{

    public HelmetAttachmentItem(Item.Settings settings, ExtendedArmorMaterial armorMaterial) {
        super(settings.armor(armorMaterial.material(), EquipmentType.HELMET).maxCount(1));
    }
}

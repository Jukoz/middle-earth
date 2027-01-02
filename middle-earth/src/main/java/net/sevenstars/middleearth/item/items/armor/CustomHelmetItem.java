package net.sevenstars.middleearth.item.items.armor;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.HelmetAttachmentDataComponent;
import net.sevenstars.middleearth.item.utils.armor.ExtendedArmorMaterial;

public class CustomHelmetItem extends ArmorItem {

    public CustomHelmetItem(ExtendedArmorMaterial material, Settings settings) {
        super(material, settings.armor(material.material(), EquipmentType.HELMET).maxCount(1));
    }

    public static void toggleHoodState(ServerPlayerEntity player){
        ItemStack stack = player.getEquippedStack(EquipmentSlot.HEAD);
        if(!(stack.getItem() instanceof CustomHelmetItem || stack.getItem() instanceof HelmetAttachmentItem)) return;

        HelmetAttachmentDataComponent hood = stack.get(DataComponentTypesME.HELMET_ATTACHMENT_DATA);
        if (hood == null || hood.helmetAttachment().getConstantState() != null) return;

        stack.set(DataComponentTypesME.HELMET_ATTACHMENT_DATA, hood.withDown(!hood.down()));
        player.sendMessage(Text.translatable("alert." + MiddleEarth.MOD_ID + (hood.down() ? ".hood_up" : ".hood_down")), true);
    }
}

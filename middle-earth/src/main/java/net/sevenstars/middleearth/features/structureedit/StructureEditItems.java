package net.sevenstars.middleearth.features.structureedit;

import net.minecraft.item.Item;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.features.structureedit.item.BuildersToolItem;

public class StructureEditItems {
    // In no tab of its own, see StructureEdit
    public static final Item BUILDERS_TOOL = ItemRegistrar.register("builders_tool", BuildersToolItem::new, new Item.Settings().maxCount(1), null);
}

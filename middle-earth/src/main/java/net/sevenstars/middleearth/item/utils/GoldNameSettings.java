package net.sevenstars.middleearth.item.utils;

import net.minecraft.component.ComponentMap;
import net.minecraft.item.Item;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

// For noble, elite and similar gear. Item sets ITEM_NAME last, so adding it as a component would be overwritten
public class GoldNameSettings extends Item.Settings {
    @Override
    protected ComponentMap getValidatedComponents(Text name, Identifier modelId) {
        return super.getValidatedComponents(name.copy().formatted(Formatting.GOLD), modelId);
    }
}

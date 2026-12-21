package net.sevenstars.middleearth.features.cooking.cheese;

import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.features.cooking.brew.Brew;
import net.sevenstars.middleearth.features.cooking.brew.BrewBaseItem;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import net.sevenstars.middleearth.item.DataComponentTypesME;

/** A paper-wrapped curd of one cheese, on its way to a keg; it fills four of a keg's servings. "Shire Cheese Curd". */
public class CheeseCurdItem extends BrewBaseItem {
    public CheeseCurdItem(Settings settings) {
        super(settings, Cheese.CURD_SERVINGS);
    }

    @Override
    public Text getName(ItemStack stack) {
        BrewContents cheese = stack.get(DataComponentTypesME.BREW);
        return cheese == null ? Text.translatable(getTranslationKey()) : Text.translatable(getTranslationKey() + ".of", Brew.name(cheese.brew()));
    }
}

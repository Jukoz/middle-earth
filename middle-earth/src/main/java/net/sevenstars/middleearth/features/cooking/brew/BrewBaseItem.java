package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.item.DataComponentTypesME;

/**
 * A bottle or bucket of a pot-boiled brew base, carried to a keg: a bottle is one serving, a bucket a full pot's four.
 * Named after its base ("Bottle of Cider Must").
 */
public class BrewBaseItem extends Item {
    public final int servings;

    public BrewBaseItem(Settings settings, int servings) {
        super(settings);
        this.servings = servings;
    }

    @Override
    public Text getName(ItemStack stack) {
        BrewContents base = stack.get(DataComponentTypesME.BREW);
        if (base == null) return super.getName(stack);
        String key = "brew." + base.brew().getNamespace() + "." + base.brew().getPath() + ".base";
        return Text.translatable(getTranslationKey() + ".of", Text.translatable(key));
    }
}

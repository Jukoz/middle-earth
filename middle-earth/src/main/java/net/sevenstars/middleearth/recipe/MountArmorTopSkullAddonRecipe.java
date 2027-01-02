package net.sevenstars.middleearth.recipe;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.sevenstars.middleearth.item.EquipmentItemsME;
import net.sevenstars.middleearth.item.dataComponents.MountArmorAddonComponent;

public class MountArmorTopSkullAddonRecipe extends MountArmorSkullAddonRecipe {
    public MountArmorTopSkullAddonRecipe(CraftingRecipeCategory category) {
        super(category, Items.STICK);
    }

    @Override
    protected boolean accepts(ItemStack armor) {
        return armor.isOf(EquipmentItemsME.WARG_MORDOR_PLATE_ARMOR) || armor.isOf(EquipmentItemsME.WARG_GUNDABAD_PLATE_ARMOR);
    }

    @Override
    protected boolean hasSkull(MountArmorAddonComponent addons) {
        return addons.topArmorAddon();
    }

    @Override
    protected MountArmorAddonComponent addSkull(MountArmorAddonComponent addons) {
        return new MountArmorAddonComponent(true, addons.sideArmorAddon());
    }

    @Override
    public RecipeSerializer<? extends SpecialCraftingRecipe> getSerializer() {
        return RecipeSerializerRegistryME.CUSTOM_MOUNT_ARMOR_TOP_SKULL_ADDON;
    }
}

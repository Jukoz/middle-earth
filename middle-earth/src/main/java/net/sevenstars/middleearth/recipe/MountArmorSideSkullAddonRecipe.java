package net.sevenstars.middleearth.recipe;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.sevenstars.middleearth.item.dataComponents.MountArmorAddonComponent;
import net.sevenstars.middleearth.utils.ItemTagsME;

public class MountArmorSideSkullAddonRecipe extends MountArmorSkullAddonRecipe {
    public MountArmorSideSkullAddonRecipe(CraftingRecipeCategory category) {
        super(category, Items.STRING);
    }

    @Override
    protected boolean accepts(ItemStack armor) {
        return armor.isIn(ItemTagsME.WARG_ARMORS);
    }

    @Override
    protected boolean hasSkull(MountArmorAddonComponent addons) {
        return addons.sideArmorAddon();
    }

    @Override
    protected MountArmorAddonComponent addSkull(MountArmorAddonComponent addons) {
        return new MountArmorAddonComponent(addons.topArmorAddon(), true);
    }

    @Override
    public RecipeSerializer<? extends SpecialCraftingRecipe> getSerializer() {
        return RecipeSerializerRegistryME.CUSTOM_MOUNT_ARMOR_SIDE_SKULL_ADDON;
    }
}

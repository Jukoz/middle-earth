package net.sevenstars.middleearth.recipe;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.World;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.MountArmorAddonComponent;

public abstract class MountArmorSkullAddonRecipe extends SpecialCraftingRecipe {
    private static final MountArmorAddonComponent NO_ADDONS = new MountArmorAddonComponent(false, false);

    private final Item binding;

    protected MountArmorSkullAddonRecipe(CraftingRecipeCategory category, Item binding) {
        super(category);
        this.binding = binding;
    }

    protected abstract boolean accepts(ItemStack armor);

    protected abstract boolean hasSkull(MountArmorAddonComponent addons);

    protected abstract MountArmorAddonComponent addSkull(MountArmorAddonComponent addons);

    @Override
    public boolean matches(CraftingRecipeInput input, World world) {
        boolean hasArmor = false;
        boolean hasBinding = false;
        boolean hasSkull = false;

        for(ItemStack stack : input.getStacks()) {
            if (stack.isEmpty()) continue;
            if (!hasArmor && accepts(stack) && !hasSkull(getAddons(stack))) {
                hasArmor = true;
            } else if (!hasBinding && stack.isOf(this.binding)) {
                hasBinding = true;
            } else if (!hasSkull && stack.isOf(Items.SKELETON_SKULL)) {
                hasSkull = true;
            } else {
                return false;
            }
        }
        return hasArmor && hasBinding && hasSkull;
    }

    @Override
    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        for(ItemStack stack : input.getStacks()) {
            if (accepts(stack)) {
                ItemStack output = stack.copyWithCount(1);
                output.set(DataComponentTypesME.MOUNT_ARMOR_DATA, addSkull(getAddons(stack)));
                return output;
            }
        }
        return ItemStack.EMPTY;
    }

    private static MountArmorAddonComponent getAddons(ItemStack armor) {
        return armor.getOrDefault(DataComponentTypesME.MOUNT_ARMOR_DATA, NO_ADDONS);
    }
}

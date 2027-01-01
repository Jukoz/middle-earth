package net.sevenstars.middleearth.utils;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

public class ItemUtil {

    public static Identifier getIdentifier(Item item){
        return Registries.ITEM.getId(item);
    }

    public static boolean hasRoomForOne(Inventory inventory, ItemStack stack) {
        return inventory.containsAny(other -> other.isEmpty()
                || ItemStack.areItemsAndComponentsEqual(stack, other) && other.getCount() < inventory.getMaxCount(other));
    }

    public static boolean isBannedGoldenFood(ItemStack stack, World world) {
        return !ServerConfigME.ENABLE_GOLDEN_FOOD_RECIPES && DimensionRegistryME.isInMiddleEarth(world)
                && (stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.GOLDEN_CARROT));
    }
}

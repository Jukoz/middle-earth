package net.sevenstars.middleearth.block.special.remains;

import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.sevenstars.middleearth.utils.ItemTagsME;
import net.minecraft.registry.tag.TagKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.SkeletonBlock;
import net.sevenstars.middleearth.block.special.skull.OldSkullBlock;

/**
 * Which gear slots a skeleton or skull block has, and which slot an item goes in. Skull and ribcage counts follow the
 * block models: poses 1-4 have one skull, 8 has two, 9's pile has five; poses 1-6 have a ribcage. Skulls on their own
 * wear one helm and nothing else.
 */
public final class RemainsLayout {
    public enum Kind { HELM, CHEST, PROP, NONE }

    /** Extra items that may be propped among the bones beside weapons, tools and shields. */
    public static final TagKey<Item> EXTRA_PROPS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("remains_props"));

    private static final int[] SKULLS = {0, 1, 1, 1, 1, 0, 0, 0, 2, 5};
    private static final int LAST_RIBCAGE_POSE = 6;

    private RemainsLayout() {}

    public static int skulls(BlockState state) {
        if (state.getBlock() instanceof SkeletonBlock) return SKULLS[state.get(SkeletonBlock.POSE)];
        return state.getBlock() instanceof OldSkullBlock ? 1 : 0;
    }

    public static boolean ribcage(BlockState state) {
        return state.getBlock() instanceof SkeletonBlock && state.get(SkeletonBlock.POSE) <= LAST_RIBCAGE_POSE;
    }

    public static int props(BlockState state) {
        return state.getBlock() instanceof SkeletonBlock ? 2 : 0;
    }

    public static Kind kindOf(ItemStack stack) {
        if (stack.isEmpty()) return Kind.NONE;
        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        if (equippable != null && !stack.contains(DataComponentTypes.GLIDER)) {
            if (equippable.slot() == EquipmentSlot.HEAD) return Kind.HELM;
            if (equippable.slot() == EquipmentSlot.CHEST) return Kind.CHEST;
        }
        if (stack.contains(DataComponentTypes.WEAPON) || stack.contains(DataComponentTypes.TOOL)
            || stack.contains(DataComponentTypes.BLOCKS_ATTACKS) || stack.contains(DataComponentTypes.PIERCING_WEAPON)
            || stack.contains(DataComponentTypes.KINETIC_WEAPON) || stack.getItem() instanceof RangedWeaponItem
            || stack.isIn(EXTRA_PROPS)) return Kind.PROP;
        return Kind.NONE;
    }

    public static boolean isShield(ItemStack stack) {
        return stack.contains(DataComponentTypes.BLOCKS_ATTACKS);
    }

    /** What a prop is for when deciding which props make a sensible kit together. */
    public enum Role { SHIELD, MELEE, RANGED, OTHER }

    public static Role roleOf(ItemStack stack) {
        if (isShield(stack) || stack.isIn(ItemTagsME.BROKEN_RELIC_SHIELDS)) return Role.SHIELD;
        if (stack.isIn(ItemTagsME.BROKEN_RELIC_WEAPONS)) return Role.MELEE;
        if (stack.getItem() instanceof RangedWeaponItem) return Role.RANGED;
        // picks, shovels and hoes carry a weapon component too, but lie beside a weapon as the tools they are
        if (stack.isIn(ItemTags.PICKAXES) || stack.isIn(ItemTags.SHOVELS) || stack.isIn(ItemTags.HOES)) return Role.OTHER;
        if (stack.contains(DataComponentTypes.WEAPON) || stack.contains(DataComponentTypes.PIERCING_WEAPON)
            || stack.contains(DataComponentTypes.KINETIC_WEAPON)) return Role.MELEE;
        return Role.OTHER;
    }

    /**
     * Whether a prop may lie beside those already chosen: a fighter carries one weapon, melee or ranged, and one
     * shield at most, never a shield with a bow, and no two of the same item.
     */
    public static boolean goesWith(List<ItemStack> kit, ItemStack stack) {
        Role role = roleOf(stack);
        for (ItemStack other : kit) {
            if (other.isOf(stack.getItem())) return false;
            Role taken = roleOf(other);
            boolean weapon = role == Role.MELEE || role == Role.RANGED;
            boolean otherWeapon = taken == Role.MELEE || taken == Role.RANGED;
            if (role == Role.SHIELD && taken == Role.SHIELD) return false;
            if (weapon && otherWeapon) return false;
            if (role == Role.SHIELD && taken == Role.RANGED || role == Role.RANGED && taken == Role.SHIELD) return false;
        }
        return true;
    }
}

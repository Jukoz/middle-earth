package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.sevenstars.middleearth.item.ResourceItemsME;

/** Cosmetic tusk caps and nose ring a Stoutsnout wears, each fitted with the material it is made of. */
public enum StoutsnoutTrim {
    NONE(null),
    LEATHER(Items.LEATHER),
    COPPER(Items.COPPER_INGOT),
    BRONZE(ResourceItemsME.BRONZE_INGOT),
    GOLD(Items.GOLD_NUGGET),
    KHAZAD_STEEL(ResourceItemsME.KHAZAD_STEEL_INGOT),
    ALMANDINE(ResourceItemsME.RED_AGATE_SHARD);

    private final Item material;

    StoutsnoutTrim(Item material) {
        this.material = material;
    }

    public String id() {
        return name().toLowerCase();
    }

    public static StoutsnoutTrim byIndex(int index) {
        return index >= 0 && index < values().length ? values()[index] : NONE;
    }

    public static StoutsnoutTrim of(ItemStack stack) {
        for (StoutsnoutTrim trim : values()) if (trim.material != null && stack.isOf(trim.material)) return trim;
        return NONE;
    }
}

package net.sevenstars.middleearth.item.utils;

import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.WeaponTypeDataComponent;

public enum RangedWeaponTypesME implements StringIdentifiable {

    // Arrow speed is 0.8 of a player's full draw (3.0 bow, 5.0 longbow, 3.15 crossbow)
    // A crossbow loads in vanilla's 25 ticks and is held aimed for the rest of its draw
    BOW("bow", false, 512, 20, 2.4f),
    NOBLE_BOW("bow", false, 768, 20, 2.4f),
    LONGBOW("longbow", true, 384, 30, 4.0f),
    NOBLE_LONGBOW("longbow", true, 512, 30, 4.0f),

    CROSSBOW("crossbow", false, 512, 40, 2.5f),
    NOBLE_CROSSBOW("crossbow", false, 768, 40, 2.5f),
    ;

    public final String name;
    public final Boolean twoHanded;
    public final int durability;
    // Ticks an npc holds the string before it lets go
    public final int drawTicks;
    // Blocks a tick the arrow leaves an npc's bow at
    public final float arrowSpeed;

    RangedWeaponTypesME(String name, boolean twoHanded, int durability, int drawTicks, float arrowSpeed){
        this.name = name;
        this.twoHanded = twoHanded;
        this.durability = durability;
        this.drawTicks = drawTicks;
        this.arrowSpeed = arrowSpeed;
    }

    // The type a stack's weapon type data names. One with none is vanilla's or a crossbow, and draws as its kind
    public static RangedWeaponTypesME of(ItemStack stack) {
        WeaponTypeDataComponent data = stack.get(DataComponentTypesME.WEAPON_TYPE_DATA);
        for(RangedWeaponTypesME type : values()) {
            if(data != null && type.name.equals(data.type()))
                return type;
        }
        return stack.getItem() instanceof CrossbowItem ? CROSSBOW : BOW;
    }

    @Override
    public String asString() {
        return this.name;
    }
}

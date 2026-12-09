package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.minecraft.util.StringIdentifiable;

/** The casting bench's moulds, with the molten metal (144 = one ingot) one pour into them takes. */
public enum CrucibleMould implements StringIdentifiable {
    NUGGET("nugget", 144),
    INGOT("ingot", 144),
    ROD("rod", 288),
    ARMOR_PLATE("armor_plate", 288),
    LARGE_ROD("large_rod", 432);

    private final String name;
    public final int amount;

    CrucibleMould(String name, int amount) {
        this.name = name;
        this.amount = amount;
    }

    @Override
    public String asString() {
        return name;
    }

    public CrucibleMould next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static CrucibleMould byName(String name) {
        for (CrucibleMould mould : values()) {
            if (mould.name.equals(name)) return mould;
        }
        return INGOT;
    }
}

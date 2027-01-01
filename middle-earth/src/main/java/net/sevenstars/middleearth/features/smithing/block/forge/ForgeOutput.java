package net.sevenstars.middleearth.features.smithing.block.forge;

import org.jetbrains.annotations.Nullable;

public enum ForgeOutput {
    // Cheapest first, the forge screen relies on it
    NUGGET(16),
    INGOT(144),
    ROD(288),
    ARMOR_PLATE(288),
    LARGE_ROD(432);

    private final int cost;

    ForgeOutput(int cost) {
        this.cost = cost;
    }

    public int getCost() {
        return cost;
    }

    // Starts at 1, 0 is the mode switch button
    public int getId() {
        return ordinal() + 1;
    }

    @Nullable
    public static ForgeOutput byId(int id) {
        return id >= 1 && id <= values().length ? values()[id - 1] : null;
    }
}

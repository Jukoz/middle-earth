package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.minecraft.util.StringIdentifiable;

/**
 * The five blocks of a crucible, as offsets in the model's frame (x toward the bench, y up): the hearth with the
 * lid's hoist above it, the flue, and the casting bench whose far half runs into the third block.
 */
public enum CruciblePart implements StringIdentifiable {
    HEARTH("hearth", 0, 0),
    HOIST_LOW("hoist_low", 0, 1),
    HOIST_HIGH("hoist_high", 0, 2),
    FLUE("flue", 1, 0),
    BENCH("bench", 2, 0);

    private final String name;
    public final int along, up;

    CruciblePart(String name, int along, int up) {
        this.name = name;
        this.along = along;
        this.up = up;
    }

    @Override
    public String asString() {
        return name;
    }

    public boolean isHoist() {
        return this == HOIST_LOW || this == HOIST_HIGH;
    }
}

package net.sevenstars.middleearth.block.special.refinery;

import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

/** Every cell of the build by name, in RefineryLayout.PARTS order; a refinery part block's {@code part} is one of these. */
public enum RefineryCell implements StringIdentifiable {
    HEARTH,
    BASE_BACK_LEFT, BASE_BACK, BASE_BACK_RIGHT, BASE_LEFT, BASE_RIGHT, BASE_FRONT_LEFT, BASE_FRONT_RIGHT,
    BARS,
    POT,
    WALL_BACK_LEFT, WALL_BACK, WALL_LEFT, WALL_FRONT_LEFT, WALL_FRONT,
    MOUTH,
    POUR_LEVER,
    ROOF,
    ROOF_BACK_LEFT, ROOF_BACK, ROOF_LEFT, ROOF_FRONT_LEFT, ROOF_FRONT,
    CHIMNEY,
    BASIN,
    PEDESTAL,
    MOULD,
    BELLOWS;

    private final String id = name().toLowerCase(Locale.ROOT);

    @Override
    public String asString() {
        return id;
    }

    /** The Hearth is its own block and the mouth stays empty, so neither is ever a part block. */
    public boolean isPart() {
        return this != HEARTH && this != MOUTH;
    }
}

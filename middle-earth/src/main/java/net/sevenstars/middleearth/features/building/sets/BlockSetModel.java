package net.sevenstars.middleearth.features.building.sets;

// Which models a set's blocks get
public enum BlockSetModel {
    PLAIN,
    COLUMN,
    WOOD,
    STRIPPED_WOOD,
    PLANKS,
    WINDOW;

    public boolean isLog() {
        return this == WOOD || this == STRIPPED_WOOD;
    }
}

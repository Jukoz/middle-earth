package net.sevenstars.middleearth.gui.utils;

public enum CycledSelectionButtonType {
    NORMAL(0),
    SILVER(38),
    GOLD(76);

    public final static int WIDTH = 102;
    public final static int HEIGHT = 18;
    public final int uvY;
    CycledSelectionButtonType(int uvY) {
        this.uvY = uvY;
    }
}

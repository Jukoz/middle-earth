package net.sevenstars.middleearth.gui.utils;

public enum CycledSelectionButtonType {
    NORMAL(0,0),
    SILVER(0, 38),
    GOLD(0, 76);

    public final static int WIDTH = 102;
    public final static int HEIGHT = 18;
    public final int uvX;
    public final int uvY;
    CycledSelectionButtonType(int uvX, int uvY) {
        this.uvX = uvX;
        this.uvY = uvY;
    }
}

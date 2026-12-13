package net.sevenstars.middleearth.resources.datas.common;

public enum AffinityLevel {
    HOSTILE,
    NEUTRAL,
    FRIENDLY,
    ALLY;

    public boolean isFriendly() {
        return this == FRIENDLY || this == ALLY;
    }
}

package net.sevenstars.middleearth.perf;

/** A locator-bar tracker that decides when its next position update is due. */
public interface ThrottledWaypoint {
    boolean middleearth$due();
}

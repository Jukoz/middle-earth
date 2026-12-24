package net.sevenstars.middleearth.client.render;

/** The last frame a section was in the visible list (RebuildSeenMixin). */
public interface SeenSection {
    int middleearth$seen();

    void middleearth$see(int frame);
}

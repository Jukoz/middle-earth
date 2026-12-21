package net.sevenstars.middleearth.client.render;

/** Detail tier carried by an entity (last frame's, for hysteresis) and by its render state (this frame's). */
public interface EntityLodHolder {
    int middleearth$lod();

    void middleearth$setLod(int tier);
}

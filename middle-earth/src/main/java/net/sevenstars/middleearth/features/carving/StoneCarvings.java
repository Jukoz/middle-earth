package net.sevenstars.middleearth.features.carving;

import net.sevenstars.middleearth.common.feature.Feature;

/**
 * Stone carvings: text cut into a stone face with a smithing hammer and an off-hand chisel, in Latin, Tengwar or Cirth.
 * Kept per chunk (no block entity), drawn client-side as a depth-offset decal, brushed away with a brush. A mithril
 * chisel can cut Elven and Dwarven scripts in ithildin, which only shows under the night sky.
 */
public class StoneCarvings implements Feature {
    @Override
    public void register() {
        Feature.load(CarvingStore.class);
        CarvingServer.register();
    }
}

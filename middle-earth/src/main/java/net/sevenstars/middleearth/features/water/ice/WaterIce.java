package net.sevenstars.middleearth.features.water.ice;

import net.sevenstars.middleearth.common.feature.Feature;

/**
 * Water ice: ponds, lakes and rivers that freeze and thaw with the season, from frosty banks to border ice, floating
 * pans and frozen reaches. Rules in RiverIce, placement in RiverIceTicker, blocks in RiverIceBlocks.
 */
public class WaterIce implements Feature {
    @Override
    public void register() {
        Feature.load(RiverIceBlocks.class, RiverIceTicker.class);
        RiverIceTicker.register();
    }
}

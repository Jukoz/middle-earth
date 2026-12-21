package net.sevenstars.middleearth.features.water.ice;

import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.render.BlockRenderLayer;
import net.sevenstars.middleearth.common.feature.ClientFeature;

/** Sheet ice draws like vanilla ice; pans are cut out of their texture. */
public class WaterIceClient implements ClientFeature {
    @Override
    public void registerClient() {
        BlockRenderLayerMap.putBlock(RiverIceBlocks.SHEET_ICE, BlockRenderLayer.TRANSLUCENT);
        BlockRenderLayerMap.putBlock(RiverIceBlocks.ICE_PAN, BlockRenderLayer.CUTOUT);
    }
}

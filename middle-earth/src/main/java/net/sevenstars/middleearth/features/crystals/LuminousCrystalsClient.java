package net.sevenstars.middleearth.features.crystals;

import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.block.Block;
import net.minecraft.client.render.BlockRenderLayer;
import net.sevenstars.middleearth.common.feature.ClientFeature;

public class LuminousCrystalsClient implements ClientFeature {
    @Override
    public void registerClient() {
        for (Block block : new Block[]{LuminousBlocks.SMALL_LUMINOUS_BUD, LuminousBlocks.MEDIUM_LUMINOUS_BUD, LuminousBlocks.LARGE_LUMINOUS_BUD,
                LuminousBlocks.LUMINOUS_CRYSTAL_CLUSTER, LuminousBlocks.CRYSTAL_BRAZIER}) {
            BlockRenderLayerMap.putBlock(block, BlockRenderLayer.CUTOUT);
        }
    }
}

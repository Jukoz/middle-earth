package net.sevenstars.middleearth.features.instruments.client;

import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BlockRenderLayer;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.features.instruments.InstrumentItem;
import net.sevenstars.middleearth.features.instruments.Instruments;

/** Opens the note screen when an instrument is used, and draws the harp's strings with cut-out gaps. */
public class InstrumentsClient implements ClientFeature {
    @Override
    public void registerClient() {
        InstrumentItem.openScreen = (kind, hand) -> MinecraftClient.getInstance().setScreen(new InstrumentScreen(kind));
        BlockRenderLayerMap.putBlock(Instruments.ELVEN_HARP, BlockRenderLayer.CUTOUT);
    }
}

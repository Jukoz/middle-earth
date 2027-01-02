package net.sevenstars.middleearth.features.artisan;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.render.BlockRenderLayer;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.features.artisan.gui.ArtisanTableScreen;
import net.sevenstars.middleearth.features.artisan.network.ArtisanRecipePacket;

public class ArtisanClient implements ClientFeature {
    @Override
    public void registerClient() {
        HandledScreens.register(ArtisanScreenHandlers.ARTISAN_SCREEN_HANDLER, ArtisanTableScreen::new);
        BlockRenderLayerMap.putBlock(ArtisanBlocks.ORCISH_ARTISAN_TABLE, BlockRenderLayer.CUTOUT);

        ClientPlayNetworking.registerGlobalReceiver(ArtisanRecipePacket.ID, ArtisanRecipePacket::process);
    }
}

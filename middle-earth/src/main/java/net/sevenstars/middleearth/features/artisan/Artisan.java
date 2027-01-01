package net.sevenstars.middleearth.features.artisan;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.artisan.network.ArtisanIndexPacket;
import net.sevenstars.middleearth.features.artisan.network.ArtisanRecipePacket;
import net.sevenstars.middleearth.features.artisan.network.ArtisanTableTabPacket;

public class Artisan implements Feature {
    @Override
    public void register() {
        Feature.load(ArtisanBlocks.class);
        ArtisanScreenHandlers.register();
        Feature.load(ArtisanItems.class);

        PayloadTypeRegistry.playS2C().register(ArtisanRecipePacket.ID, ArtisanRecipePacket.CODEC);
        PayloadTypeRegistry.playC2S().register(ArtisanIndexPacket.ID, ArtisanIndexPacket.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ArtisanIndexPacket.ID, ArtisanIndexPacket::process);
        PayloadTypeRegistry.playC2S().register(ArtisanTableTabPacket.ID, ArtisanTableTabPacket.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ArtisanTableTabPacket.ID, ArtisanTableTabPacket::process);
    }
}

package net.sevenstars.middleearth.features.inscription;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.inscription.network.InscriptionEnchantInfoPacket;
import net.sevenstars.middleearth.features.inscription.network.InscriptionWordUpdatePacket;

public class Inscription implements Feature {
    @Override
    public void register() {
        Feature.load(InscriptionBlocks.class);
        InscriptionScreenHandlers.register();
        Feature.load(InscriptionItems.class);

        PayloadTypeRegistry.playS2C().register(InscriptionEnchantInfoPacket.ID, InscriptionEnchantInfoPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(InscriptionWordUpdatePacket.ID, InscriptionWordUpdatePacket.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(InscriptionWordUpdatePacket.ID, InscriptionWordUpdatePacket::process);
    }
}

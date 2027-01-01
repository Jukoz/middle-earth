package net.sevenstars.middleearth.features.inscription;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.inscription.network.InscriptionEnchantInfoPacket;

public class Inscription implements Feature {
    @Override
    public void register() {
        Feature.load(InscriptionBlocks.class);
        InscriptionScreenHandlers.register();
        Feature.load(InscriptionItems.class);

        PayloadTypeRegistry.playS2C().register(InscriptionEnchantInfoPacket.ID, InscriptionEnchantInfoPacket.CODEC);
    }
}

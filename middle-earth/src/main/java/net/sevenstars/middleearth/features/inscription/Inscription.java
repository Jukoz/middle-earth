package net.sevenstars.middleearth.features.inscription;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.inscription.network.InscriptionConfirmationPacket;
import net.sevenstars.middleearth.features.inscription.network.InscriptionEnchantInfoPacket;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

public class Inscription implements Feature {
    @Override
    public void register() {
        Feature.load(InscriptionBlocks.class);
        InscriptionScreenHandlers.register();
        Feature.load(InscriptionItems.class);

        PayloadTypeRegistry.playS2C().register(InscriptionEnchantInfoPacket.ID, InscriptionEnchantInfoPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(InscriptionConfirmationPacket.ID, InscriptionConfirmationPacket.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(InscriptionConfirmationPacket.ID, InscriptionConfirmationPacket::process);

        ServerLifecycleEvents.SERVER_STARTED.register(server ->
                server.getRegistryManager().getOrThrow(DynamicRegistriesME.INSCRIPTION).stream()
                        .filter(phrase -> server.getRegistryManager().getOptionalEntry(phrase.enchantment()).isEmpty())
                        .forEach(phrase -> MiddleEarth.LOGGER.logWarn("Inscription for unknown enchantment " + phrase.enchantment().getValue())));
    }
}

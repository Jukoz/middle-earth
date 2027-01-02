package net.sevenstars.middleearth.features.inscription.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.inscription.InscriptionOffer;
import net.sevenstars.middleearth.features.inscription.gui.InscriptionTableScreenHandler;

// What the player saw, a second click must not buy the next level
public record InscriptionConfirmationPacket(InscriptionOffer offer) implements CustomPayload {
    public static final Id<InscriptionConfirmationPacket> ID = new Id<>(MiddleEarth.id("inscription_confirmation_packet"));
    public static final PacketCodec<RegistryByteBuf, InscriptionConfirmationPacket> CODEC = PacketCodec.tuple(
            InscriptionOffer.PACKET_CODEC, InscriptionConfirmationPacket::offer,
            InscriptionConfirmationPacket::new
    );

    @Override
    public Id<InscriptionConfirmationPacket> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        if (context.player().currentScreenHandler instanceof InscriptionTableScreenHandler screenHandler) {
            screenHandler.enchantItem(this.offer);
        }
    }
}

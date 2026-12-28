package net.sevenstars.middleearth.features.inscription.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.inscription.InscriptionWord;
import net.sevenstars.middleearth.features.inscription.gui.InscriptionTableScreenHandler;

public class InscriptionWordUpdatePacket implements CustomPayload {
    public static final Id<InscriptionWordUpdatePacket> ID = new Id<>(MiddleEarth.id("inscription_word_update_packet"));
    public static final PacketCodec<RegistryByteBuf, InscriptionWordUpdatePacket> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, p -> p.add,
            InscriptionWord.PACKET_CODEC, p -> p.word,
            InscriptionWordUpdatePacket::new
    );

    private final boolean add;
    private final InscriptionWord word;

    public InscriptionWordUpdatePacket(boolean add, InscriptionWord word) {
        this.add = add;
        this.word = word;
    }

    @Override
    public Id<InscriptionWordUpdatePacket> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        if (context.player().currentScreenHandler instanceof InscriptionTableScreenHandler screenHandler) {
            screenHandler.updateWords(this.add, this.word);
        }
    }
}

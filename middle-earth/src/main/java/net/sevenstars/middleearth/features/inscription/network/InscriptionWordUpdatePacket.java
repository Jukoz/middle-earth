package net.sevenstars.middleearth.features.inscription.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.inscription.InscriptionWord;
import net.sevenstars.middleearth.features.inscription.gui.InscriptionTableScreenHandler;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;

public class InscriptionWordUpdatePacket extends ClientToServerPacket<InscriptionWordUpdatePacket> {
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

    @Override
    public PacketCodec<RegistryByteBuf, InscriptionWordUpdatePacket> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        try{
            context.player().getEntityWorld().getServer().execute(() -> {
                if (context.player().currentScreenHandler instanceof InscriptionTableScreenHandler screenHandler) {
                    screenHandler.updateWords(this.add, this.word);
                }
            });
        }catch (Exception e){
            MiddleEarth.LOGGER.logError("InscriptionWordUpdate error: ", e);
        }
    }
}

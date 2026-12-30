package net.sevenstars.middleearth.features.inscription.network;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.entry.RegistryEntry;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.inscription.gui.InscriptionTableScreenHandler;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;

public class InscriptionConfirmationPacket extends ClientToServerPacket<InscriptionConfirmationPacket> {
    public static final Id<InscriptionConfirmationPacket> ID = new Id<>(MiddleEarth.id("inscription_confirmation_packet"));
    public static final PacketCodec<RegistryByteBuf, InscriptionConfirmationPacket> CODEC = PacketCodec.tuple(
            Enchantment.ENTRY_PACKET_CODEC, p -> p.enchantment,
            PacketCodecs.INTEGER, p -> p.level,
            InscriptionConfirmationPacket::new
    );

    // What the player saw, a second click must not buy the next level
    private final RegistryEntry<Enchantment> enchantment;
    private final int level;

    public InscriptionConfirmationPacket(RegistryEntry<Enchantment> enchantment, int level) {
        this.enchantment = enchantment;
        this.level = level;
    }

    @Override
    public Id<InscriptionConfirmationPacket> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, InscriptionConfirmationPacket> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        try{
            context.player().getEntityWorld().getServer().execute(() -> {
                if (context.player().currentScreenHandler instanceof InscriptionTableScreenHandler screenHandler) {
                    screenHandler.enchantItem(this.enchantment, this.level);
                }
            });
        }catch (Exception e){
            MiddleEarth.LOGGER.logError("InscriptionConfirmation error: ", e);
        }
    }
}

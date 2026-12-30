package net.sevenstars.middleearth.features.artisan.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.artisan.gui.ArtisanTableScreenHandler;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;

public class ArtisanIndexPacket extends ClientToServerPacket<ArtisanIndexPacket> {
    public static final Id<ArtisanIndexPacket> ID = new Id<>(MiddleEarth.id("artisan_index_packet"));
    public static final PacketCodec<RegistryByteBuf, ArtisanIndexPacket> CODEC = PacketCodec.tuple(
            PacketCodecs.INTEGER, p -> p.index,
            PacketCodecs.INTEGER, p -> p.outputsVersion,
            PacketCodecs.INTEGER, p -> p.syncId,
            ArtisanIndexPacket::new
    );

    public int getIndex() {
        return index;
    }

    public int getSyncId() {
        return syncId;
    }

    private final int index;
    private final int outputsVersion;
    private final int syncId;

    public ArtisanIndexPacket(int index, int outputsVersion, int syncId) {
        this.index = index;
        this.outputsVersion = outputsVersion;
        this.syncId = syncId;
    }

    @Override
    public Id<ArtisanIndexPacket> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, ArtisanIndexPacket> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        try{
            context.player().getEntityWorld().getServer().execute(() -> {
                ServerPlayerEntity player = context.player();
                ScreenHandler screenHandler = player.currentScreenHandler;
                if (screenHandler.syncId == this.syncId && screenHandler instanceof ArtisanTableScreenHandler artisanTableScreenHandler) {
                    artisanTableScreenHandler.updateIndex(this.index, this.outputsVersion);
                }
            });
        }catch (Exception e){
            MiddleEarth.LOGGER.logError("Artisan Table Packet error: ", e);
        }
    }
}

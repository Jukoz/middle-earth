package net.sevenstars.middleearth.features.artisan.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.screen.ScreenHandler;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.artisan.gui.ArtisanTableScreenHandler;

public record ArtisanIndexPacket(int index, int outputsVersion, int syncId) implements CustomPayload {
    public static final Id<ArtisanIndexPacket> ID = new Id<>(MiddleEarth.id("artisan_index_packet"));
    public static final PacketCodec<RegistryByteBuf, ArtisanIndexPacket> CODEC = PacketCodec.tuple(
            PacketCodecs.INTEGER, ArtisanIndexPacket::index,
            PacketCodecs.INTEGER, ArtisanIndexPacket::outputsVersion,
            PacketCodecs.INTEGER, ArtisanIndexPacket::syncId,
            ArtisanIndexPacket::new
    );

    @Override
    public Id<ArtisanIndexPacket> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        ScreenHandler screenHandler = context.player().currentScreenHandler;
        if (screenHandler.syncId == this.syncId && screenHandler instanceof ArtisanTableScreenHandler artisanTableScreenHandler) {
            artisanTableScreenHandler.updateIndex(this.index, this.outputsVersion);
        }
    }
}

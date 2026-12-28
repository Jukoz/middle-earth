package net.sevenstars.middleearth.features.artisan.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.artisan.gui.ArtisanTableScreenHandler;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;

public class ArtisanTableTabPacket implements CustomPayload {
    public static final Id<ArtisanTableTabPacket> ID = new Id<>(MiddleEarth.id("artisan_table_tab_packet"));
    public static final PacketCodec<RegistryByteBuf, ArtisanTableTabPacket> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, p -> p.shapeId,
            PacketCodecs.INTEGER, p -> p.syncId,
            ArtisanTableTabPacket::new
    );

    private final String shapeId;
    private final int syncId;

    public ArtisanTableTabPacket(String shapeId, int syncId) {
        this.shapeId = shapeId;
        this.syncId = syncId;
    }

    @Override
    public Id<ArtisanTableTabPacket> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        ServerPlayerEntity player = context.player();
        ScreenHandler screenHandler = player.currentScreenHandler;
        if (screenHandler.syncId == this.syncId && screenHandler instanceof ArtisanTableScreenHandler artisanTableScreenHandler) {
            artisanTableScreenHandler.changeTab(shapeId);
        }
    }
}

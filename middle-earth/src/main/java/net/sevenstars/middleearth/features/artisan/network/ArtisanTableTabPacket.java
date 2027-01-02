package net.sevenstars.middleearth.features.artisan.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.artisan.gui.ArtisanTableInputsShape;
import net.sevenstars.middleearth.features.artisan.gui.ArtisanTableScreenHandler;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;

public record ArtisanTableTabPacket(String shapeId, int syncId) implements CustomPayload {
    public static final Id<ArtisanTableTabPacket> ID = new Id<>(MiddleEarth.id("artisan_table_tab_packet"));
    public static final PacketCodec<RegistryByteBuf, ArtisanTableTabPacket> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, ArtisanTableTabPacket::shapeId,
            PacketCodecs.INTEGER, ArtisanTableTabPacket::syncId,
            ArtisanTableTabPacket::new
    );

    @Override
    public Id<ArtisanTableTabPacket> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        ServerPlayerEntity player = context.player();
        ScreenHandler screenHandler = player.currentScreenHandler;
        ArtisanTableInputsShape shape = ArtisanTableInputsShape.getShape(shapeId);
        if (shape != null && screenHandler.syncId == this.syncId && screenHandler instanceof ArtisanTableScreenHandler artisanTableScreenHandler) {
            artisanTableScreenHandler.changeTab(shape);
        }
    }
}

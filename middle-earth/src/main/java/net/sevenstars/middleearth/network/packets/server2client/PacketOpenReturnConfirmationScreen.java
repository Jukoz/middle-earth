package net.sevenstars.middleearth.network.packets.server2client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.gui.return_confirmation.ReturnConfirmationScreen;
import net.sevenstars.middleearth.utils.PlayerUtil;

public record PacketOpenReturnConfirmationScreen(float delay) implements CustomPayload {
    public static final Id<PacketOpenReturnConfirmationScreen> ID = new Id<>(MiddleEarth.id("packet_open_return_confirmation_screen"));
    public static final PacketCodec<RegistryByteBuf, PacketOpenReturnConfirmationScreen> CODEC = PacketCodec.tuple(
            PacketCodecs.FLOAT, PacketOpenReturnConfirmationScreen::delay,
            PacketOpenReturnConfirmationScreen::new
    );

    public static void send(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, new PacketOpenReturnConfirmationScreen(PlayerUtil.getTeleportDelay(player)));
    }

    @Override
    public Id<PacketOpenReturnConfirmationScreen> getId() {
        return ID;
    }

    @Environment(EnvType.CLIENT)
    public void process(ClientPlayNetworking.Context context) {
        context.client().setScreen(new ReturnConfirmationScreen(delay));
    }
}

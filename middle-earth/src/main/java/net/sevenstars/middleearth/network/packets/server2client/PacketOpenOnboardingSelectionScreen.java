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
import net.sevenstars.middleearth.gui.onboarding.OnboardingSelectionScreen;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.utils.PlayerUtil;

public record PacketOpenOnboardingSelectionScreen(float delay, boolean canChooseFaction) implements CustomPayload {
    public static final Id<PacketOpenOnboardingSelectionScreen> ID = new Id<>(MiddleEarth.id("packet_open_onboarding_selection_screen"));
    public static final PacketCodec<RegistryByteBuf, PacketOpenOnboardingSelectionScreen> CODEC = PacketCodec.tuple(
            PacketCodecs.FLOAT, PacketOpenOnboardingSelectionScreen::delay,
            PacketCodecs.BOOLEAN, PacketOpenOnboardingSelectionScreen::canChooseFaction,
            PacketOpenOnboardingSelectionScreen::new
    );

    public static void send(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, new PacketOpenOnboardingSelectionScreen(PlayerUtil.getTeleportDelay(player), FactionUtil.canChooseFaction(player)));
    }

    @Override
    public Id<PacketOpenOnboardingSelectionScreen> getId() {
        return ID;
    }

    @Environment(EnvType.CLIENT)
    public void process(ClientPlayNetworking.Context context) {
        context.client().setScreen(new OnboardingSelectionScreen(delay, canChooseFaction));
    }
}

package net.sevenstars.middleearth.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.sevenstars.middleearth.network.packets.server2client.*;

public class ClientNetworkHandlerME {
    public static void register() {
        // Application [CLIENT SIDE]
        ClientPlayNetworking.registerGlobalReceiver(PacketForceOnboardingScreen.ID, PacketForceOnboardingScreen::process);
        ClientPlayNetworking.registerGlobalReceiver(PacketOpenOnboardingSelectionScreen.ID, PacketOpenOnboardingSelectionScreen::process);
        ClientPlayNetworking.registerGlobalReceiver(PacketOpenReturnConfirmationScreen.ID, PacketOpenReturnConfirmationScreen::process);
        ClientPlayNetworking.registerGlobalReceiver(PacketOpenMapScreen.ID, PacketOpenMapScreen::process);
        ClientPlayNetworking.registerGlobalReceiver(PacketConfigAction.ID, PacketConfigAction::process);
    }
}

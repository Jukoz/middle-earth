package net.sevenstars.middleearth.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.sevenstars.middleearth.network.packets.client2server.*;
import net.sevenstars.middleearth.network.packets.server2client.*;

public class ServerNetworkHandlerME {
    public static void register() {
        // Server to client
        PayloadTypeRegistry.playS2C().register(PacketOpenOnboardingSelectionScreen.ID, PacketOpenOnboardingSelectionScreen.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketOpenReturnConfirmationScreen.ID, PacketOpenReturnConfirmationScreen.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketForceOnboardingScreen.ID, PacketForceOnboardingScreen.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketOpenMapScreen.ID, PacketOpenMapScreen.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketConfigAction.ID, PacketConfigAction.CODEC);

        // Client to server
        PayloadTypeRegistry.playC2S().register(PacketStructureManagerRespawnEntities.ID, PacketStructureManagerRespawnEntities.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PacketStructureManagerRespawnEntities.ID, PacketStructureManagerRespawnEntities::process);
        PayloadTypeRegistry.playC2S().register(PacketStructureManagerShowAllEntities.ID, PacketStructureManagerShowAllEntities.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PacketStructureManagerShowAllEntities.ID, PacketStructureManagerShowAllEntities::process);
        PayloadTypeRegistry.playC2S().register(PacketStructureNestUpdateBlockEntityRequest.ID, PacketStructureNestUpdateBlockEntityRequest.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PacketStructureNestUpdateBlockEntityRequest.ID, PacketStructureNestUpdateBlockEntityRequest::process);
        PayloadTypeRegistry.playC2S().register(PacketStructureManagerUpdateBlockEntityRequest.ID, PacketStructureManagerUpdateBlockEntityRequest.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PacketStructureManagerUpdateBlockEntityRequest.ID, PacketStructureManagerUpdateBlockEntityRequest::process);
        PayloadTypeRegistry.playC2S().register(PacketConfirmOnboarding.ID, PacketConfirmOnboarding.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PacketConfirmOnboarding.ID, PacketConfirmOnboarding::process);
        PayloadTypeRegistry.playC2S().register(PacketTeleportToDynamicWorldCoordinate.ID, PacketTeleportToDynamicWorldCoordinate.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PacketTeleportToDynamicWorldCoordinate.ID, PacketTeleportToDynamicWorldCoordinate::process);
        PayloadTypeRegistry.playC2S().register(PacketTeleportToCurrentSpawn.ID, PacketTeleportToCurrentSpawn.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PacketTeleportToCurrentSpawn.ID, PacketTeleportToCurrentSpawn::process);
        PayloadTypeRegistry.playC2S().register(PacketTeleportToCurrentOverworldSpawn.ID, PacketTeleportToCurrentOverworldSpawn.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PacketTeleportToCurrentOverworldSpawn.ID, PacketTeleportToCurrentOverworldSpawn::process);
        PayloadTypeRegistry.playC2S().register(HoodStateTogglePacket.ID, HoodStateTogglePacket.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(HoodStateTogglePacket.ID, HoodStateTogglePacket::process);
    }
}

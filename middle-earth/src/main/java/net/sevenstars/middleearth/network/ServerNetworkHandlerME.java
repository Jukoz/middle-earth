package net.sevenstars.middleearth.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.sevenstars.middleearth.network.packets.client2server.*;
import net.sevenstars.middleearth.network.packets.server2client.*;

public class ServerNetworkHandlerME {
    public static void register() {
        // REGISTRY : Server to client
        PayloadTypeRegistry.playS2C().register(PacketOnboardingResult.ID, PacketOnboardingResult.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketForceOnboardingScreen.ID, PacketForceOnboardingScreen.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketOpenMapScreen.ID, PacketOpenMapScreen.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketConfigAction.ID, PacketConfigAction.CODEC);

        // REGISTRY : Client to server
        PayloadTypeRegistry.playC2S().register(PacketStructureManagerRespawnEntities.ID, PacketStructureManagerRespawnEntities.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketStructureManagerShowAllEntities.ID, PacketStructureManagerShowAllEntities.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketStructureNestUpdateBlockEntityRequest.ID, PacketStructureNestUpdateBlockEntityRequest.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketStructureManagerUpdateBlockEntityRequest.ID, PacketStructureManagerUpdateBlockEntityRequest.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketConfirmOnboarding.ID, PacketConfirmOnboarding.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketTeleportToDynamicWorldCoordinate.ID, PacketTeleportToDynamicWorldCoordinate.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketTeleportToCurrentSpawn.ID, PacketTeleportToCurrentSpawn.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketTeleportToCurrentOverworldSpawn.ID, PacketTeleportToCurrentOverworldSpawn.CODEC);
        PayloadTypeRegistry.playC2S().register(HoodStateTogglePacket.ID, HoodStateTogglePacket.CODEC);

        // Application [SERVER SIDE]
        ServerPlayNetworking.registerGlobalReceiver(PacketStructureManagerRespawnEntities.ID, PacketStructureManagerRespawnEntities::process);
        ServerPlayNetworking.registerGlobalReceiver(PacketStructureManagerShowAllEntities.ID, PacketStructureManagerShowAllEntities::process);
        ServerPlayNetworking.registerGlobalReceiver(PacketStructureNestUpdateBlockEntityRequest.ID, PacketStructureNestUpdateBlockEntityRequest::process);
        ServerPlayNetworking.registerGlobalReceiver(PacketStructureManagerUpdateBlockEntityRequest.ID, PacketStructureManagerUpdateBlockEntityRequest::process);
        ServerPlayNetworking.registerGlobalReceiver(PacketConfirmOnboarding.ID, PacketConfirmOnboarding::process);
        ServerPlayNetworking.registerGlobalReceiver(PacketTeleportToDynamicWorldCoordinate.ID, PacketTeleportToDynamicWorldCoordinate::process);
        ServerPlayNetworking.registerGlobalReceiver(PacketTeleportToCurrentSpawn.ID, PacketTeleportToCurrentSpawn::process);
        ServerPlayNetworking.registerGlobalReceiver(PacketTeleportToCurrentOverworldSpawn.ID, PacketTeleportToCurrentOverworldSpawn::process);
        ServerPlayNetworking.registerGlobalReceiver(HoodStateTogglePacket.ID, HoodStateTogglePacket::process);
    }
}

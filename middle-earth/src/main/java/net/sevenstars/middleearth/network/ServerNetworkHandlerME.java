package net.sevenstars.middleearth.network;

import net.sevenstars.middleearth.features.artisan.network.ArtisanIndexPacket;
import net.sevenstars.middleearth.features.artisan.network.ArtisanRecipePacket;
import net.sevenstars.middleearth.features.artisan.network.ArtisanTableTabPacket;

import net.sevenstars.middleearth.features.inscription.network.InscriptionConfirmationPacket;
import net.sevenstars.middleearth.features.inscription.network.InscriptionEnchantInfoPacket;
import net.sevenstars.middleearth.features.inscription.network.InscriptionWordUpdatePacket;

import net.sevenstars.middleearth.features.smithing.network.AnvilIndexPacket;
import net.sevenstars.middleearth.features.smithing.network.ShapingAnvilRecipePacket;

import net.sevenstars.middleearth.features.structureedit.net.PacketJigsawFits;
import net.sevenstars.middleearth.features.structureedit.net.PacketJigsawFitsRequest;
import net.sevenstars.middleearth.features.structureedit.net.PacketSectionEditRequest;
import net.sevenstars.middleearth.features.structureedit.net.PacketSectionJoinRequest;
import net.sevenstars.middleearth.features.structureedit.net.PacketStructureBoundsRequest;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.PacketCodecs;
import net.sevenstars.api.network.ServerNetworkHandlerAPI;
import net.sevenstars.api.network.connections.IConnectionToClient;
import net.sevenstars.middleearth.network.packets.client2server.*;
import net.sevenstars.middleearth.network.packets.server2client.*;

public class ServerNetworkHandlerME extends ServerNetworkHandlerAPI {
    public static void register(IConnectionToClient connection) {
        // REGISTRY : Server to client
        PayloadTypeRegistry.playS2C().register(PacketOnboardingResult.ID, PacketOnboardingResult.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketForceOnboardingScreen.ID, PacketForceOnboardingScreen.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketLivingEntityData.ID, PacketLivingEntityData.CODEC);
        PayloadTypeRegistry.playS2C().register(InscriptionEnchantInfoPacket.ID, InscriptionEnchantInfoPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(ShapingAnvilRecipePacket.ID, ShapingAnvilRecipePacket.CODEC);
        PayloadTypeRegistry.playS2C().register(ArtisanRecipePacket.ID, ArtisanRecipePacket.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketOpenMapScreen.ID, PacketOpenMapScreen.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketOpenActionWheel.ID, PacketOpenActionWheel.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketConfigAction.ID, PacketConfigAction.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketJigsawFits.ID, PacketJigsawFits.CODEC);
        PayloadTypeRegistry.playS2C().register(PacketCrosshairHud.ID, PacketCrosshairHud.CODEC);

        // REGISTRY : Client to server
        PayloadTypeRegistry.playC2S().register(PacketStructureMarkerEditRequest.ID, PacketStructureMarkerEditRequest.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketBedTagUpdateRequest.ID, PacketBedTagUpdateRequest.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketBedLinkRequest.ID, PacketBedLinkRequest.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketStructureBoundsRequest.ID, PacketStructureBoundsRequest.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketJigsawFitsRequest.ID, PacketJigsawFitsRequest.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketSectionJoinRequest.ID, PacketSectionJoinRequest.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketSectionEditRequest.ID, PacketSectionEditRequest.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketSetAffiliation.ID, PacketSetAffiliation.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketSetRace.ID, PacketSetRace.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketTeleportToDynamicWorldCoordinate.ID, PacketTeleportToDynamicWorldCoordinate.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketTeleportToCustomCoordinate.ID, PacketTeleportToCustomCoordinate.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketTeleportToDynamicCoordinate.ID, PacketTeleportToDynamicCoordinate.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketTeleportToCurrentSpawn.ID, PacketTeleportToCurrentSpawn.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketTeleportToCurrentOverworldSpawn.ID, PacketCodecs.codec(MapCodec.unit(new PacketTeleportToCurrentOverworldSpawn()).codec()));
        PayloadTypeRegistry.playC2S().register(PacketSetSpawnData.ID, PacketSetSpawnData.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketOnboardingRequest.ID, PacketCodecs.codec(MapCodec.unit(new PacketOnboardingRequest()).codec()));
        PayloadTypeRegistry.playC2S().register(InscriptionWordUpdatePacket.ID, InscriptionWordUpdatePacket.CODEC);
        PayloadTypeRegistry.playC2S().register(InscriptionConfirmationPacket.ID, PacketCodecs.codec(MapCodec.unit(new InscriptionConfirmationPacket()).codec()));
        PayloadTypeRegistry.playC2S().register(AnvilIndexPacket.ID, AnvilIndexPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(ArtisanIndexPacket.ID, ArtisanIndexPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(ArtisanTableTabPacket.ID, ArtisanTableTabPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(HoodStateTogglePacket.ID, PacketCodecs.codec(MapCodec.unit(new HoodStateTogglePacket()).codec()));
        PayloadTypeRegistry.playC2S().register(PacketActionWheelRequest.ID, PacketActionWheelRequest.CODEC);
        PayloadTypeRegistry.playC2S().register(net.sevenstars.middleearth.network.packets.client2server.PacketAnvilGrip.ID,
            net.sevenstars.middleearth.network.packets.client2server.PacketAnvilGrip.CODEC);
        PayloadTypeRegistry.playC2S().register(net.sevenstars.middleearth.network.packets.client2server.PacketForgeHold.ID,
            net.sevenstars.middleearth.network.packets.client2server.PacketForgeHold.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketActionWheelChoose.ID, PacketActionWheelChoose.CODEC);
        PayloadTypeRegistry.playC2S().register(PacketCrosshairHudRequest.ID, PacketCrosshairHudRequest.CODEC);

        // Application [SERVER SIDE]
        ServerPlayNetworking.registerGlobalReceiver(PacketStructureMarkerEditRequest.ID, wrapServerHandler(connection, PacketStructureMarkerEditRequest::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketBedTagUpdateRequest.ID, wrapServerHandler(connection, PacketBedTagUpdateRequest::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketBedLinkRequest.ID, wrapServerHandler(connection, PacketBedLinkRequest::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketStructureBoundsRequest.ID, wrapServerHandler(connection, PacketStructureBoundsRequest::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketJigsawFitsRequest.ID, wrapServerHandler(connection, PacketJigsawFitsRequest::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketSectionJoinRequest.ID, wrapServerHandler(connection, PacketSectionJoinRequest::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketSectionEditRequest.ID, wrapServerHandler(connection, PacketSectionEditRequest::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketSetAffiliation.ID, wrapServerHandler(connection, PacketSetAffiliation::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketSetRace.ID, wrapServerHandler(connection, PacketSetRace::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketTeleportToCurrentOverworldSpawn.ID, wrapServerHandler(connection, PacketTeleportToCurrentOverworldSpawn::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketTeleportToDynamicWorldCoordinate.ID, wrapServerHandler(connection, PacketTeleportToDynamicWorldCoordinate::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketTeleportToCustomCoordinate.ID, wrapServerHandler(connection, PacketTeleportToCustomCoordinate::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketTeleportToDynamicCoordinate.ID, wrapServerHandler(connection, PacketTeleportToDynamicCoordinate::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketTeleportToCurrentSpawn.ID, wrapServerHandler(connection, PacketTeleportToCurrentSpawn::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketSetSpawnData.ID, wrapServerHandler(connection, PacketSetSpawnData::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketOnboardingRequest.ID, wrapServerHandler(connection, PacketOnboardingRequest::process));
        ServerPlayNetworking.registerGlobalReceiver(InscriptionWordUpdatePacket.ID, wrapServerHandler(connection, InscriptionWordUpdatePacket::process));
        ServerPlayNetworking.registerGlobalReceiver(InscriptionConfirmationPacket.ID, wrapServerHandler(connection, InscriptionConfirmationPacket::process));
        ServerPlayNetworking.registerGlobalReceiver(AnvilIndexPacket.ID, wrapServerHandler(connection, AnvilIndexPacket::process));
        ServerPlayNetworking.registerGlobalReceiver(ArtisanIndexPacket.ID, wrapServerHandler(connection, ArtisanIndexPacket::process));
        ServerPlayNetworking.registerGlobalReceiver(ArtisanTableTabPacket.ID, wrapServerHandler(connection, ArtisanTableTabPacket::process));
        ServerPlayNetworking.registerGlobalReceiver(HoodStateTogglePacket.ID, wrapServerHandler(connection, HoodStateTogglePacket::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketActionWheelRequest.ID, wrapServerHandler(connection, PacketActionWheelRequest::process));
        ServerPlayNetworking.registerGlobalReceiver(net.sevenstars.middleearth.network.packets.client2server.PacketAnvilGrip.ID,
            wrapServerHandler(connection, net.sevenstars.middleearth.network.packets.client2server.PacketAnvilGrip::process));
        ServerPlayNetworking.registerGlobalReceiver(net.sevenstars.middleearth.network.packets.client2server.PacketForgeHold.ID,
            wrapServerHandler(connection, net.sevenstars.middleearth.network.packets.client2server.PacketForgeHold::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketActionWheelChoose.ID, wrapServerHandler(connection, PacketActionWheelChoose::process));
        ServerPlayNetworking.registerGlobalReceiver(PacketCrosshairHudRequest.ID, wrapServerHandler(connection, PacketCrosshairHudRequest::process));
    }
}

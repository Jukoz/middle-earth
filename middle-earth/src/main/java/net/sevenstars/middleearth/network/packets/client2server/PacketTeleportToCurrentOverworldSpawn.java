package net.sevenstars.middleearth.network.packets.client2server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.item.items.StarlightPhialItem;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.world.dimension.PlayerTravel;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public class PacketTeleportToCurrentOverworldSpawn implements CustomPayload {
    public static final Id<PacketTeleportToCurrentOverworldSpawn> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_teleport_to_current_overworld_spawn"));
    public static final PacketTeleportToCurrentOverworldSpawn INSTANCE = new PacketTeleportToCurrentOverworldSpawn();
    public static final PacketCodec<RegistryByteBuf, PacketTeleportToCurrentOverworldSpawn> CODEC = PacketCodec.unit(INSTANCE);

    private PacketTeleportToCurrentOverworldSpawn() {
    }

    @Override
    public Id<PacketTeleportToCurrentOverworldSpawn> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        ServerPlayerEntity player = context.player();
        if(ServerConfigME.ENABLE_RETURN_TO_OVERWORLD && StarlightPhialItem.canTravelFrom(player, DimensionRegistryME.ME_WORLD_KEY)){
            PlayerTravel.teleportPlayerToOverworld(player);
            StarlightPhialItem.consumeHeld(player);
        } else {
            StarlightPhialItem.refuseTravel(player);
        }
    }
}
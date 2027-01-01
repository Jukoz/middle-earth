package net.sevenstars.middleearth.network.packets.client2server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.items.StarlightPhialItem;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;


public class PacketTeleportToCurrentSpawn implements CustomPayload {
    public static final Id<PacketTeleportToCurrentSpawn> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_teleport_current_spawn"));
    public static final PacketTeleportToCurrentSpawn INSTANCE = new PacketTeleportToCurrentSpawn();
    public static final PacketCodec<RegistryByteBuf, PacketTeleportToCurrentSpawn> CODEC = PacketCodec.unit(INSTANCE);

    private PacketTeleportToCurrentSpawn() {}

    @Override
    public Id<PacketTeleportToCurrentSpawn> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        ServerPlayerEntity player = context.player();
        if(!StarlightPhialItem.canTravelFrom(player, World.OVERWORLD) || FactionUtil.teleportToFactionSpawn(player) == null)
            StarlightPhialItem.refuseTravel(player);
    }
}
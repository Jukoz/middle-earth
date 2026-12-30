package net.sevenstars.middleearth.network.packets.client2server;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.item.items.StarlightPhialItem;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;


public class PacketTeleportToCurrentSpawn extends ClientToServerPacket<PacketTeleportToCurrentSpawn> {
    public static final Id<PacketTeleportToCurrentSpawn> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_teleport_current_spawn"));
    public static final PacketTeleportToCurrentSpawn INSTANCE = new PacketTeleportToCurrentSpawn();
    public static final PacketCodec<RegistryByteBuf, PacketTeleportToCurrentSpawn> CODEC = PacketCodec.unit(INSTANCE);

    private PacketTeleportToCurrentSpawn() {}

    @Override
    public Id<PacketTeleportToCurrentSpawn> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketTeleportToCurrentSpawn> streamCodec() {
        return CODEC;
    }



    @Override
    public void process(ServerPacketContext context) {
        context.player().getEntityWorld().getServer().execute(() -> {
            ServerPlayerEntity player = context.player();
            if(!StarlightPhialItem.canTravelFrom(player, World.OVERWORLD) || FactionUtil.teleportToFactionSpawn(player) == null)
                StarlightPhialItem.refuseTravel(player);
        });
    }
}
package net.sevenstars.middleearth.network.packets.client2server;

import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.item.items.StarlightPhialItem;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;


public class PacketTeleportToCurrentOverworldSpawn extends ClientToServerPacket<PacketTeleportToCurrentOverworldSpawn> {
    public static final Id<PacketTeleportToCurrentOverworldSpawn> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_teleport_to_current_overworld_spawn"));
    public static final PacketTeleportToCurrentOverworldSpawn INSTANCE = new PacketTeleportToCurrentOverworldSpawn();
    public static final PacketCodec<RegistryByteBuf, PacketTeleportToCurrentOverworldSpawn> CODEC = PacketCodec.unit(INSTANCE);

    @Override
    public Id<PacketTeleportToCurrentOverworldSpawn> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketTeleportToCurrentOverworldSpawn> streamCodec() {
        return CODEC;
    }



    @Override
    public void process(ServerPacketContext context) {
        try{
            context.player().getEntityWorld().getServer().execute(() -> {
                ServerPlayerEntity player = context.player();
                if(ServerConfigME.ENABLE_RETURN_TO_OVERWORLD && StarlightPhialItem.canTravelFrom(player, DimensionRegistryME.ME_WORLD_KEY)){
                    DimensionRegistryME.teleportPlayerToOverworld(player);
                    StarlightPhialItem.consumeHeld(player);
                } else {
                    StarlightPhialItem.refuseTravel(player);
                }
            });
        } catch (Exception e){
            MiddleEarth.LOGGER.logError("PacketTeleportToCurrentOverworldSpawn::Apply - Tried applying the return to overworld packet",e);
        }
    }
}
package net.sevenstars.middleearth.network.packets.client2server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

public class PacketTeleportToCurrentSpawn implements CustomPayload {
    public static final Id<PacketTeleportToCurrentSpawn> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_teleport_current_spawn"));
    public static final PacketTeleportToCurrentSpawn INSTANCE = new PacketTeleportToCurrentSpawn();
    public static final PacketCodec<RegistryByteBuf, PacketTeleportToCurrentSpawn> CODEC = PacketCodec.unit(INSTANCE);

    private PacketTeleportToCurrentSpawn() {
    }

    @Override
    public Id<PacketTeleportToCurrentSpawn> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        if(PlayerDataService.playerPassedOnboarding(context.player())){
            SpawnData spawnData = PlayerDataService.getPlayerSpawnData(context.player(), context.player().getEntityWorld());
            if(spawnData == null)
                return;
            DimensionRegistryME.teleportToSpawn(context.player(), spawnData.getBlockPos(), false);
        }
    }
}
package net.sevenstars.middleearth.network.packets.client2server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.permissions.PermissionsME;
import net.sevenstars.middleearth.world.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.world.dimension.PlayerTravel;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public record PacketTeleportToDynamicWorldCoordinate(double xCoordinate, double zCoordinate) implements CustomPayload {
    public static final Id<PacketTeleportToDynamicWorldCoordinate> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_teleport_dynamic_world_coordinate"));
    public static final PacketCodec<RegistryByteBuf, PacketTeleportToDynamicWorldCoordinate> CODEC = PacketCodec.tuple(
            PacketCodecs.DOUBLE, PacketTeleportToDynamicWorldCoordinate::xCoordinate,
            PacketCodecs.DOUBLE, PacketTeleportToDynamicWorldCoordinate::zCoordinate,
            PacketTeleportToDynamicWorldCoordinate::new
    );

    @Override
    public Id<PacketTeleportToDynamicWorldCoordinate> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        if(context.player().isDead() || !PermissionsME.checkMapTeleport(context.player()))
            return;
        // NaN counts as 0 in a block position
        if(Double.isNaN(xCoordinate) || Double.isNaN(zCoordinate) || !World.isValid(BlockPos.ofFloored(xCoordinate, 0, zCoordinate)))
            return;
        ServerWorld middleEarth = context.player().getEntityWorld().getServer().getWorld(DimensionRegistryME.ME_WORLD_KEY);
        int x = MathHelper.floor(xCoordinate);
        int z = MathHelper.floor(zCoordinate);
        int ground = MiddleEarthHeightMap.getGroundHeight(x, z);
        BlockPos landing = new BlockPos(x, MiddleEarthHeightMap.getSurfaceHeight(x, z, ground) + 1, z);
        // Open water is fine to land on, and looking for a shore can load many chunks
        if(!middleEarth.isAir(landing) || !middleEarth.getFluidState(landing.down()).isIn(FluidTags.WATER)) {
            landing = DimensionRegistryME.findFreeSpawnPos(middleEarth, landing);
        }
        PlayerTravel.teleportPlayerToMe(context.player(), landing.toBottomCenterPos());
    }
}

package net.sevenstars.middleearth.network.packets.client2server;

import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.permissions.PermissionsME;
import net.sevenstars.middleearth.world.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class PacketTeleportToDynamicWorldCoordinate extends ClientToServerPacket<PacketTeleportToDynamicWorldCoordinate> {
    public static final Id<PacketTeleportToDynamicWorldCoordinate> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_teleport_dynamic_world_coordinate"));
    public static final PacketCodec<RegistryByteBuf, PacketTeleportToDynamicWorldCoordinate> CODEC = PacketCodec.tuple(
            PacketCodecs.DOUBLE, p -> p.xCoordinate,
            PacketCodecs.DOUBLE, p -> p.zCoordinate,
            PacketTeleportToDynamicWorldCoordinate::new
    );
    private final double xCoordinate;
    private final double zCoordinate;

    public PacketTeleportToDynamicWorldCoordinate(double xCoordinate, double zCoordinate){
        this.xCoordinate = xCoordinate;
        this.zCoordinate = zCoordinate;
    }
    @Override
    public Id<PacketTeleportToDynamicWorldCoordinate> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketTeleportToDynamicWorldCoordinate> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        context.player().getEntityWorld().getServer().execute(() -> {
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
            DimensionRegistryME.teleportPlayerToMe(context.player(), landing.toBottomCenterPos());
        });
    }
}

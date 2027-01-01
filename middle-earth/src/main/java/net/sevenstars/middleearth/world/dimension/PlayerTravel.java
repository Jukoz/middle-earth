package net.sevenstars.middleearth.world.dimension;

import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

public class PlayerTravel {
    public static void teleportPlayerToMe(ServerPlayerEntity player, Vec3d coordinates) {
        saveOrigin(player);
        ServerWorld middleEarth = player.getEntityWorld().getServer().getWorld(DimensionRegistryME.ME_WORLD_KEY);
        player.teleportTo(new TeleportTarget(middleEarth, coordinates, Vec3d.ZERO, 0, 0, TeleportTarget.NO_OP));
    }

    public static void setRespawnPoint(ServerPlayerEntity player, BlockPos pos) {
        player.setSpawnPoint(new ServerPlayerEntity.Respawn(WorldProperties.SpawnPoint.create(DimensionRegistryME.ME_WORLD_KEY, pos, 0, 0), true), true);
    }

    // Beds and anchors are not forced, vanilla's /spawnpoint is
    public static boolean hasForcedRespawnIn(ServerPlayerEntity player, RegistryKey<World> world) {
        ServerPlayerEntity.Respawn respawn = player.getRespawn();
        return respawn != null && respawn.forced() && respawn.respawnData().getDimension().equals(world);
    }

    public static void teleportPlayerToOverworld(ServerPlayerEntity player) {
        ServerWorld overworld = player.getEntityWorld().getServer().getOverworld();
        BlockPos landing = DimensionRegistryME.findReturnPos(overworld, getOriginOrDefault(player));
        // On top of a carpet, or a fence or wall that reaches into this block
        double height = Math.max(0, overworld.getDismountHeight(landing));
        player.teleportTo(new TeleportTarget(overworld, Vec3d.ofCenter(landing, height), Vec3d.ZERO, 0, 0, TeleportTarget.NO_OP));
    }

    public static BlockPos getOriginOrDefault(ServerPlayerEntity player) {
        BlockPos origin = PlayerDataService.getOrigin(player);
        return origin != null ? origin : getDefaultOrigin(player);
    }

    // Where returning to the overworld takes them
    public static void saveOrigin(ServerPlayerEntity player) {
        if(DimensionRegistryME.isInOverworld(player.getEntityWorld()))
            PlayerDataService.setOverworldOrigin(player, player.getBlockPos());
    }

    public static BlockPos resetOrigin(ServerPlayerEntity player) {
        BlockPos newOrigin = getDefaultOrigin(player);
        PlayerDataService.setOverworldOrigin(player, newOrigin);
        return newOrigin;
    }

    private static BlockPos getDefaultOrigin(ServerPlayerEntity player) {
        ServerWorld overworld = player.getEntityWorld().getServer().getOverworld();
        WorldProperties.SpawnPoint worldSpawn = overworld.getSpawnPoint();
        if(worldSpawn.getDimension().equals(World.OVERWORLD))
            return worldSpawn.getPos();
        // Starts in the air, so a cave at that spot isn't used
        return DimensionRegistryME.findFreeSpawnPos(overworld, BlockPos.ORIGIN.withY(overworld.getTopYInclusive()));
    }
}

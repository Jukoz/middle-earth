package net.sevenstars.middleearth.world.dimension;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.dimension.DimensionOptions;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.registries.RegistryAliasesME;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.world.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.world.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.world.map.MiddleEarthMapConfigs;
import org.joml.Vector3i;

public class DimensionRegistryME {
    private static final int SPAWN_SEARCH_RADIUS = 32;
    public static Identifier ME_DIMENSION_ID = Identifier.of(MiddleEarth.MOD_ID, "middle_earth");
    public static Identifier OW_DIMENSION_ID = Identifier.of("overworld");

    public static final RegistryKey<DimensionOptions> ME_DIMENSION_KEY =
            RegistryKey.of(RegistryKeys.DIMENSION, ME_DIMENSION_ID);

    public static RegistryKey<World> ME_WORLD_KEY =
            RegistryKey.of(RegistryKeys.WORLD, ME_DIMENSION_KEY.getValue());

    public static final RegistryKey<DimensionOptions> OW_DIMENSION_KEY =
            RegistryKey.of(RegistryKeys.DIMENSION, Identifier.of("overworld"));

    public static RegistryKey<World> OW_WORLD_KEY =
            RegistryKey.of(RegistryKeys.WORLD, OW_DIMENSION_KEY.getValue());

    public static void register() {
        Registry.register(Registries.CHUNK_GENERATOR, ME_DIMENSION_ID, MiddleEarthChunkGenerator.CODEC);
        ME_WORLD_KEY = RegistryKey.of(RegistryKeys.WORLD, ME_DIMENSION_ID);
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.CHUNK_GENERATOR, ME_DIMENSION_ID.getPath()));

        MiddleEarth.LOGGER.logDebugMsg("Registering ModDimensions for " + MiddleEarth.MOD_ID);
    }

    public static Vector3i getDimensionHeight(int x, int z) {
        MiddleEarthHeightMap.getHeight(x, z);
        int height = (int) (1 + MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x, z));
        return new Vector3i(x, height, z);
    }

    // Hills, trees and structures can cover the computed spot, then the nearest free ground is used
    public static BlockPos findFreeSpawnPos(ServerWorld world, BlockPos pos) {
        if(isFree(world, pos))
            return pos;
        for(BlockPos column : BlockPos.iterateOutwards(pos, SPAWN_SEARCH_RADIUS, 0, SPAWN_SEARCH_RADIUS)) {
            BlockPos top = getTopPosition(world, column);
            if(isFree(world, top))
                return top;
        }
        return getTopPosition(world, pos);
    }

    // Unlike the world's own lookup, this loads the chunk
    private static BlockPos getTopPosition(ServerWorld world, BlockPos pos) {
        return pos.withY(world.getChunk(pos).sampleHeightmap(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) + 1);
    }

    private static boolean isFree(ServerWorld world, BlockPos pos) {
        BlockState ground = world.getBlockState(pos.down());
        return canStandIn(world, pos) && canStandIn(world, pos.up())
                && ground.getFluidState().isEmpty() && !ground.isIn(BlockTags.LOGS);
    }

    // Vanilla's test for a forced respawn point, which lets water plants through
    private static boolean canStandIn(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock().canMobSpawnInside(state) && state.getFluidState().isEmpty();
    }

    // Returns where the player landed, which is also their new respawn point
    public static BlockPos teleportToSpawn(ServerPlayerEntity player, BlockPos spawnPos, boolean welcomeNeeded) {
        if(isInOverworld(player.getEntityWorld()))
            PlayerDataService.setOverworldOrigin(player, player.getBlockPos());
        BlockPos landing = findFreeSpawnPos(player.getEntityWorld().getServer().getWorld(ME_WORLD_KEY), spawnPos);
        teleportPlayerToMe(player, landing.toBottomCenterPos(), true, welcomeNeeded);
        return landing;
    }

    public static void teleportPlayerToMe(PlayerEntity player, Vec3d coordinates, boolean setSpawnPoint, boolean welcomeNeeded){
        if(!player.getEntityWorld().isClient()) {
            RegistryKey<World> registryKey = ME_WORLD_KEY;
            ServerWorld serverWorld = (ServerWorld) player.getEntityWorld();
            if (serverWorld != null) {

                player.teleportTo(new TeleportTarget(serverWorld.getServer().getWorld(ME_WORLD_KEY), coordinates, Vec3d.ZERO, 0, 0, new TeleportTarget.PostDimensionTransition() {
                    @Override
                    public void onTransition(Entity entity) {
                        // idk
                    }
                }));
                if(setSpawnPoint){
                    ServerPlayerEntity.Respawn respawn = new ServerPlayerEntity.Respawn(WorldProperties.SpawnPoint.create(registryKey, BlockPos.ofFloored(coordinates), player.getYaw(), 0.0F), true);
                    ((ServerPlayerEntity) player).setSpawnPoint(respawn, true);
                }
                if(welcomeNeeded)
                    FactionUtil.sendOnFactionJoinMessage(player);
            }
        }
    }

    public static boolean isInMiddleEarth(World world){
        return world.getRegistryKey().getValue().equals(ME_DIMENSION_ID);
    }

    public static boolean isInOverworld(World world){
        return world.getRegistryKey().getValue().equals(OW_DIMENSION_ID);
    }

    public static boolean teleportPlayerToOverworld(PlayerEntity player) {
        if(!player.getEntityWorld().isClient()) {
            RegistryKey<World> registryKey = OW_WORLD_KEY;
            ServerWorld serverWorld = (ServerWorld) player.getEntityWorld();
            BlockPos coordinate = PlayerDataService.getOriginOrDefault(player);

            if (serverWorld != null) {
                Vec3d coordinates = coordinate.toBottomCenterPos();
                player.teleportTo(new TeleportTarget(serverWorld.getServer().getOverworld(), coordinates, Vec3d.ZERO, 0, 0, entity -> {
                    // idk
                }));
                return true;
            }
        }
        return false;
    }

    /**
     * For future usage only, not necessary for now
     * @return world coordinate for current map coordinate selected based on map iteration/pixel weight
     */
    public static Vector3i getSpawnCoordinate(){
        Vector3i spawnCoordinate = new Vector3i(939, 90, 915);;
        double worldIteration = Math.pow(2, MiddleEarthMapConfigs.MAP_ITERATION);
        int x = (int)((spawnCoordinate.x * worldIteration));
        int z = (int)((spawnCoordinate.z * worldIteration));

        return new Vector3i(x, spawnCoordinate.y, z);
    }
}

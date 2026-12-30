package net.sevenstars.middleearth.world.dimension;

import net.minecraft.block.BlockState;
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

    // An empty void where new players wait until they have picked a faction
    public static final RegistryKey<World> LIMBO_WORLD_KEY = RegistryKey.of(RegistryKeys.WORLD, MiddleEarth.id("limbo"));
    public static final Vec3d LIMBO_POS = new Vec3d(0.5, 1, 0.5);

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
        return isSafe(world, pos) && !world.getBlockState(pos.down()).isIn(BlockTags.LOGS);
    }

    private static boolean isSafe(ServerWorld world, BlockPos pos) {
        BlockState ground = world.getBlockState(pos.down());
        return canStandIn(world, pos) && canStandIn(world, pos.up())
                && ground.blocksMovement() && ground.getFluidState().isEmpty();
    }

    // A log floor is fine to come back to, and one up is for those who left from a slab or path
    public static BlockPos findReturnPos(ServerWorld world, BlockPos origin) {
        if(isSafe(world, origin))
            return origin;
        return isSafe(world, origin.up()) ? origin.up() : findFreeSpawnPos(world, origin);
    }

    // Vanilla's test for a forced respawn point, which lets water plants through
    private static boolean canStandIn(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock().canMobSpawnInside(state) && state.getFluidState().isEmpty();
    }

    public static void teleportPlayerToMe(ServerPlayerEntity player, Vec3d coordinates){
        PlayerDataService.saveOrigin(player);
        ServerWorld middleEarth = player.getEntityWorld().getServer().getWorld(ME_WORLD_KEY);
        player.teleportTo(new TeleportTarget(middleEarth, coordinates, Vec3d.ZERO, 0, 0, TeleportTarget.NO_OP));
    }

    public static void setRespawnPoint(ServerPlayerEntity player, BlockPos pos) {
        player.setSpawnPoint(new ServerPlayerEntity.Respawn(WorldProperties.SpawnPoint.create(ME_WORLD_KEY, pos, 0, 0), true), true);
    }

    // Beds and anchors are not forced, vanilla's /spawnpoint is
    public static boolean hasForcedRespawnIn(ServerPlayerEntity player, RegistryKey<World> world) {
        ServerPlayerEntity.Respawn respawn = player.getRespawn();
        return respawn != null && respawn.forced() && respawn.respawnData().getDimension().equals(world);
    }

    public static boolean isInMiddleEarth(World world){
        return world.getRegistryKey().getValue().equals(ME_DIMENSION_ID);
    }

    public static boolean isInLimbo(World world){
        return world.getRegistryKey().equals(LIMBO_WORLD_KEY);
    }

    public static boolean isInOverworld(World world){
        return world.getRegistryKey().getValue().equals(OW_DIMENSION_ID);
    }

    public static void teleportPlayerToOverworld(ServerPlayerEntity player) {
        ServerWorld overworld = player.getEntityWorld().getServer().getOverworld();
        BlockPos landing = findReturnPos(overworld, PlayerDataService.getOriginOrDefault(player));
        // On top of a carpet, or a fence or wall that reaches into this block
        double height = Math.max(0, overworld.getDismountHeight(landing));
        player.teleportTo(new TeleportTarget(overworld, Vec3d.ofCenter(landing, height), Vec3d.ZERO, 0, 0, TeleportTarget.NO_OP));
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

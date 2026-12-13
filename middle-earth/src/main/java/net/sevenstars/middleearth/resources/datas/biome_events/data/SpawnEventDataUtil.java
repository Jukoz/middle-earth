package net.sevenstars.middleearth.resources.datas.biome_events.data;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.sevenstars.api.utils.IdentifierUtil;


public class SpawnEventDataUtil {
    // # Comparators
    static boolean compareEntitiesByType(LivingEntity entity, Identifier entityType) {
        if(entity == null)
            return false;
        return IdentifierUtil.compareId(Registries.ENTITY_TYPE.getId(entity.getType()), entityType);
    }

    // Conditions
    static boolean meetEntityThresholdRequirements(WildSpawnEventData data, World world, BlockPos pos) {
        EntityType<?> targetEntityType = Registries.ENTITY_TYPE.get(data.getEntityType());
        int sameEntityDistance = data.getSameEntityLimitDistance().orElse(256);
        int sameEntityAmount = data.getSameEntityLimitAmount().orElse(10);
        boolean sameEntitySurfaceOnly = data.getSameEntitySurfaceOnly().orElse(false);

        Box searchBox = Box.of(pos.toCenterPos(), sameEntityDistance, sameEntityDistance, sameEntityDistance);

        // TODO hand: same-NPC-class limit goes here
        int[] counts = new int[1];
        world.getOtherEntities(null, searchBox, entity -> {
            // Same entity type limit
            boolean isSurface = isSurface(world, entity.getBlockPos());
            if (entity.getType() == targetEntityType) {
                if(sameEntitySurfaceOnly && !isSurface)
                    return false;
                counts[0]++;
                if (counts[0] >= sameEntityAmount)
                    return true;
            }
            return false;
        });
        return counts[0] < sameEntityAmount;
    }

    static boolean meetLightLevelRequirement(WildSpawnEventData data, World world, BlockPos pos) {
        int currentLightLevel = world.getLightLevel(pos);
        int minimumLight = data.getLightLevelMinimum().orElse(0);
        if(currentLightLevel < minimumLight)
            return false;
        int maximumLight = data.getLightLevelMaximum().orElse(Integer.MAX_VALUE);
        return currentLightLevel < maximumLight;
    }

    static boolean meetWorldHeightRequirement(WildSpawnEventData data, BlockPos pos) {
        int currentY = pos.getY();
        if(currentY < data.getShouldSpawnAbove().orElse(Integer.MIN_VALUE))
            return false;
        return currentY < data.getShouldSpawnBelow().orElse(Integer.MAX_VALUE);
    }

    static boolean meetEnvironmentRequirements(WildSpawnEventData data, World world, BlockPos pos) {
        boolean requireSky = data.getSkyRequirement().orElse(false);
        boolean requireUnderground = data.getUndergroundRequirement().orElse(false);

        boolean isSurface = isSurface(world, pos);
        boolean isUnderground = isUnderground(world, pos);

        if (requireSky && !isSurface) {
            return false;
        }

        if (requireUnderground && !isUnderground) {
            return false;
        }

        return true;
    }

    public static boolean isSurface(World world, BlockPos pos) {
        int surfaceY = world.getTopY(
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                pos.getX(),
                pos.getZ()
        );
        return pos.getY() >= surfaceY - 1 && pos.getY() <= surfaceY + 2;
    }
    public static boolean isUnderground(World world, BlockPos pos) {
        int surfaceY = world.getTopY(
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                pos.getX(),
                pos.getZ()
        );
        return pos.getY() < surfaceY - 2;
    }

    static boolean meetNightTimeRequirement(WildSpawnEventData data, World world) {
        boolean requireNight = data.getNightRequirement().orElse(false);
        return !requireNight || world.isNight();
    }

    private static boolean meetMinimumSpaceRequirement(WildSpawnEventData data, World world, BlockPos blockPos) {
        Vec3i size = data.getMinimumSpaceCubeSize().orElse(null);
        if(size == null)
            return true;
        BlockPos max = blockPos.add(size.getX() - 1, size.getY() - 1, size.getZ() - 1);
        for (BlockPos pos : BlockPos.iterate(blockPos, max)) {
            if (!world.getBlockState(pos).isSolidBlock(world, pos)) {
                return false;
            }
        }
        return true;
    }

    public static boolean isConsideredForSpawning(WildSpawnEventData data, Identifier id, World world, BlockPos blockPos) {
        if(!data.getEntityType().equals(id))
            return false;
        if(!meetLightLevelRequirement(data, world, blockPos))
            return false;
        if(!meetWorldHeightRequirement(data, blockPos))
            return false;
        if(!meetMinimumSpaceRequirement(data, world, blockPos))
            return false;
        if(!meetEnvironmentRequirements(data, world, blockPos))
            return false;
        if(!meetNightTimeRequirement(data, world))
            return false;
        if(!meetEntityThresholdRequirements(data, world, blockPos))
            return false;
        // TODO hand: structure manager clearance check
        return true;
    }

}

package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.SpawnHelper;
import net.minecraft.world.biome.SpawnSettings;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.utils.SpawnUtil;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpawnHelper.class)
public class SpawnHelperMixin {

    // After vanilla's own checks, as a spawn let through here is announced
    @ModifyReturnValue(method = "canSpawn", at = @At("RETURN"))
    private static boolean canSpawnMixin(boolean canSpawn, ServerWorld world, SpawnGroup group, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator, SpawnSettings.SpawnEntry spawnEntry, BlockPos.Mutable pos, double squaredDistance) {
        // Only checks if in the MEM dimension (TODO : make it more datadrivne)
        return canSpawn && (!world.getRegistryKey().equals(DimensionRegistryME.ME_DIMENSION_KEY)
                || SpawnUtil.canCreatureSpawn(spawnEntry.type(), world, SpawnReason.NATURAL, pos, world.getRandom()));
    }
}

package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.structure.StructureStart;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.sevenstars.middleearth.world.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.world.gen.structure.StructureWater;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkGenerator.class)
public class StructurePlacementMixin {

    // Here rather than in Structure, so /place still works over water
    @ModifyExpressionValue(method = "trySetStructureStart", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/gen/structure/Structure;createStructureStart(Lnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/registry/RegistryKey;Lnet/minecraft/registry/DynamicRegistryManager;Lnet/minecraft/world/gen/chunk/ChunkGenerator;Lnet/minecraft/world/biome/source/BiomeSource;Lnet/minecraft/world/gen/noise/NoiseConfig;Lnet/minecraft/structure/StructureTemplateManager;JLnet/minecraft/util/math/ChunkPos;ILnet/minecraft/world/HeightLimitView;Ljava/util/function/Predicate;)Lnet/minecraft/structure/StructureStart;"))
    private StructureStart keepOffWater(StructureStart start, @Local(argsOnly = true) NoiseConfig noiseConfig, @Local(argsOnly = true) Chunk chunk) {
        if((Object) this instanceof MiddleEarthChunkGenerator generator && StructureWater.isFlooded(start, generator, chunk, noiseConfig))
            return StructureStart.DEFAULT;
        return start;
    }
}

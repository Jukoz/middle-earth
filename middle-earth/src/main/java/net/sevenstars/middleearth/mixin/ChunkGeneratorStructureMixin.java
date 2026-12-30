package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.world.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.world.gen.structure.StructureGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.LongFunction;
import java.util.function.Predicate;

@Mixin(ChunkGenerator.class)
public class ChunkGeneratorStructureMixin {
    // Here rather than in Structure, so /place still works anywhere
    @WrapOperation(method = "trySetStructureStart", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/gen/structure/Structure;createStructureStart(Lnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/registry/RegistryKey;Lnet/minecraft/registry/DynamicRegistryManager;Lnet/minecraft/world/gen/chunk/ChunkGenerator;Lnet/minecraft/world/biome/source/BiomeSource;Lnet/minecraft/world/gen/noise/NoiseConfig;Lnet/minecraft/structure/StructureTemplateManager;JLnet/minecraft/util/math/ChunkPos;ILnet/minecraft/world/HeightLimitView;Ljava/util/function/Predicate;)Lnet/minecraft/structure/StructureStart;"))
    private StructureStart middleEarth$keepOffBadGround(Structure structure, RegistryEntry<Structure> entry, RegistryKey<World> dimension,
            DynamicRegistryManager registries, ChunkGenerator generator, BiomeSource biomes, NoiseConfig noise, StructureTemplateManager templates,
            long seed, ChunkPos pos, int references, HeightLimitView world, Predicate<RegistryEntry<Biome>> validBiomes, Operation<StructureStart> original) {
        LongFunction<StructureStart> layout = layoutSeed -> original.call(structure, entry, dimension, registries, generator, biomes, noise, templates,
                layoutSeed, pos, references, world, validBiomes);
        return generator instanceof MiddleEarthChunkGenerator ? StructureGround.findSuitable(entry, seed, layout) : layout.apply(seed);
    }
}

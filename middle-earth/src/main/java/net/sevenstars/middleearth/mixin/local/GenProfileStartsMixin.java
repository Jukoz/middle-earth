package net.sevenstars.middleearth.mixin.local;

import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.placement.StructurePlacementCalculator;
import net.sevenstars.middleearth.features.generation.chunkgen.profile.GenProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Structure layout and references
@Mixin(ChunkGenerator.class)
public class GenProfileStartsMixin {
    @Inject(method = "setStructureStarts", at = @At("HEAD"))
    private void me$a(DynamicRegistryManager r, StructurePlacementCalculator c, StructureAccessor a, Chunk chunk, StructureTemplateManager m, RegistryKey<World> k, CallbackInfo ci) { GenProfile.push(); }

    @Inject(method = "setStructureStarts", at = @At("RETURN"))
    private void me$b(DynamicRegistryManager r, StructurePlacementCalculator c, StructureAccessor a, Chunk chunk, StructureTemplateManager m, RegistryKey<World> k, CallbackInfo ci) { GenProfile.pop("STAGE structure layout (setStructureStarts)"); }

    @Inject(method = "addStructureReferences", at = @At("HEAD"))
    private void me$c(StructureWorldAccess w, StructureAccessor a, Chunk chunk, CallbackInfo ci) { GenProfile.push(); }

    @Inject(method = "addStructureReferences", at = @At("RETURN"))
    private void me$d(StructureWorldAccess w, StructureAccessor a, Chunk chunk, CallbackInfo ci) { GenProfile.pop("STAGE structure references"); }
}

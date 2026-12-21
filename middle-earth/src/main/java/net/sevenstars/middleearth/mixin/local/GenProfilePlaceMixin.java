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

// Time per structure placed
@Mixin(StructureStart.class)
public class GenProfilePlaceMixin {
    @Inject(method = "place", at = @At("HEAD"))
    private void me$a(StructureWorldAccess world, StructureAccessor a, ChunkGenerator g, Random r, BlockBox box, ChunkPos pos, CallbackInfo ci) { GenProfile.push(); }

    @Inject(method = "place", at = @At("RETURN"))
    private void me$b(StructureWorldAccess world, StructureAccessor a, ChunkGenerator g, Random r, BlockBox box, ChunkPos pos, CallbackInfo ci) {
        if (!GenProfile.on) return;
        Identifier id = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getId(((StructureStart) (Object) this).getStructure());
        GenProfile.pop("structure place " + id);
    }
}

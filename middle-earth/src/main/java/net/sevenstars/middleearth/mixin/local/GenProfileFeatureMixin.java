package net.sevenstars.middleearth.mixin.local;

import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.sevenstars.middleearth.features.generation.chunkgen.profile.GenProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Time per top-level placed feature
@Mixin(PlacedFeature.class)
public class GenProfileFeatureMixin {
    @Unique
    private static final ThreadLocal<int[]> NEST = ThreadLocal.withInitial(() -> new int[1]);

    @Inject(method = "generate(Lnet/minecraft/world/StructureWorldAccess;Lnet/minecraft/world/gen/chunk/ChunkGenerator;Lnet/minecraft/util/math/random/Random;Lnet/minecraft/util/math/BlockPos;)Z", at = @At("HEAD"))
    private void me$start(StructureWorldAccess world, ChunkGenerator generator, Random random, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (GenProfile.on && NEST.get()[0]++ == 0) GenProfile.push();
    }

    @Inject(method = "generate(Lnet/minecraft/world/StructureWorldAccess;Lnet/minecraft/world/gen/chunk/ChunkGenerator;Lnet/minecraft/util/math/random/Random;Lnet/minecraft/util/math/BlockPos;)Z", at = @At("RETURN"))
    private void me$end(StructureWorldAccess world, ChunkGenerator generator, Random random, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!GenProfile.on) return;
        if (--NEST.get()[0] == 0) {
            Identifier id = world.getRegistryManager().getOrThrow(RegistryKeys.PLACED_FEATURE).getId((PlacedFeature) (Object) this);
            GenProfile.pop("feature " + (id == null ? ((PlacedFeature) (Object) this).feature().value().feature().getClass().getSimpleName() : id));
        }
    }
}

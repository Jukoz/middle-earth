package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.client.render.BiomeCellCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

// Tint blending reuses each position's fuzzy biome-cell pick instead of rehashing it for every window it falls in
@Mixin(ClientWorld.class)
public abstract class TintBiomeCacheMixin {
    @WrapOperation(method = "calculateColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/world/ClientWorld;getBiome(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/registry/entry/RegistryEntry;"))
    private RegistryEntry<Biome> middleearth$cachedCell(ClientWorld world, BlockPos pos, Operation<RegistryEntry<Biome>> original) {
        return BiomeCellCache.biome(world, pos);
    }
}

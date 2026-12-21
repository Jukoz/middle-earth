package net.sevenstars.middleearth.mixin.trees;

import net.minecraft.world.ChunkRegion;
import net.minecraft.world.gen.feature.TreeFeature;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.ForestAge;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks.ProceduralTreePlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Trees placed by chunk generation take their age from the forest around them; /place and saplings do not
@Mixin(TreeFeature.class)
public abstract class ForestAgeMixin {
    @Inject(method = "generate(Lnet/minecraft/world/gen/feature/util/FeatureContext;)Z", at = @At("HEAD"), cancellable = true)
    private void middleearth$readForest(FeatureContext<TreeFeatureConfig> context, CallbackInfoReturnable<Boolean> cir) {
        // structures built after trees would otherwise leave trunks and crowns poking through their walls
        if (context.getWorld() instanceof ChunkRegion && context.getConfig().trunkPlacer instanceof ProceduralTreePlacer placer && !placer.placedByStructure()
                && ForestAge.insideStructure(context.getWorld(), context.getOrigin())) {
            cir.setReturnValue(false);
            return;
        }
        Growth.setForestMaturity(context.getWorld() instanceof ChunkRegion && context.getConfig().trunkPlacer instanceof ProceduralTreePlacer p && !p.placedByStructure()
                ? ForestAge.maturity(context.getWorld(), context.getOrigin()) : null);
    }

    @Inject(method = "generate(Lnet/minecraft/world/gen/feature/util/FeatureContext;)Z", at = @At("RETURN"))
    private void middleearth$forgetForest(FeatureContext<TreeFeatureConfig> context, CallbackInfoReturnable<Boolean> cir) {
        Growth.setForestMaturity(null);
    }
}

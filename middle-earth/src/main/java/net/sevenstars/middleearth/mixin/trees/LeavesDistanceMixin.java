package net.sevenstars.middleearth.mixin.trees;

import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;

// Generated tree pieces hold leaves up like logs do, for vanilla and Middle-earth leaves alike
@Mixin(LeavesBlock.class)
public abstract class LeavesDistanceMixin {
    @Inject(method = "getOptionalDistanceFromLog", at = @At("HEAD"), cancellable = true)
    private static void middleearth$treePartsCountAsLogs(BlockState state, CallbackInfoReturnable<OptionalInt> cir) {
        if (TreeParts.isTreePart(state)) {
            cir.setReturnValue(OptionalInt.of(0));
        }
    }
}

package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplate.StructureBlockInfo;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.settlement.OffLimits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

// Off limits tags go in and out of a template with their blocks
@Mixin(StructureTemplate.class)
public class StructureTemplateMixin {
    @ModifyExpressionValue(method = "place", at = @At(value = "INVOKE", target = "Lnet/minecraft/structure/StructureTemplate;process(Lnet/minecraft/world/ServerWorldAccess;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/structure/StructurePlacementData;Ljava/util/List;)Ljava/util/List;"))
    private List<StructureBlockInfo> placeOffLimits(List<StructureBlockInfo> blocks, @Local(argsOnly = true) ServerWorldAccess world, @Local(argsOnly = true) StructurePlacementData placement) {
        OffLimits.place(world, blocks, placement.getBoundingBox());
        return blocks;
    }

    @WrapOperation(method = "saveFromWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/structure/StructureTemplate;categorize(Lnet/minecraft/structure/StructureTemplate$StructureBlockInfo;Ljava/util/List;Ljava/util/List;Ljava/util/List;)V"))
    private void saveOffLimits(StructureBlockInfo info, List<StructureBlockInfo> whole, List<StructureBlockInfo> withNbt, List<StructureBlockInfo> other, Operation<Void> original,
                          @Local(argsOnly = true) World world, @Local(argsOnly = true) BlockPos start) {
        original.call(OffLimits.save(world, start.add(info.pos()), info), whole, withNbt, other);
    }
}

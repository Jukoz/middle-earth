package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.pool.StructurePoolBasedGenerator;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.sevenstars.middleearth.features.generation.gen.structure.JigsawFreeSpace;
import org.apache.commons.lang3.mutable.MutableObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StructurePoolBasedGenerator.class)
public abstract class StructurePoolBasedGeneratorMixin {
    // The structure's bounds less its start piece
    @WrapOperation(method = "generate(Lnet/minecraft/world/gen/noise/NoiseConfig;IZLnet/minecraft/world/gen/chunk/ChunkGenerator;Lnet/minecraft/structure/StructureTemplateManager;Lnet/minecraft/world/HeightLimitView;Lnet/minecraft/util/math/random/Random;Lnet/minecraft/registry/Registry;Lnet/minecraft/structure/PoolStructurePiece;Ljava/util/List;Lnet/minecraft/util/shape/VoxelShape;Lnet/minecraft/structure/pool/alias/StructurePoolAliasLookup;Lnet/minecraft/structure/StructureLiquidSettings;)V",
            at = @At(value = "NEW", target = "(Ljava/lang/Object;)Lorg/apache/commons/lang3/mutable/MutableObject;"))
    private static MutableObject<VoxelShape> middleEarth$boxFreeSpace(Object bounds, Operation<MutableObject<VoxelShape>> original, @Local(argsOnly = true) PoolStructurePiece start) {
        // Nothing is left of the bounds: vanilla treats that as nothing fitting
        if(((VoxelShape) bounds).isEmpty())
            return original.call(bounds);
        JigsawFreeSpace space = new JigsawFreeSpace(((VoxelShape) bounds).getBoundingBox());
        space.take(Box.from(start.getBoundingBox()));
        return original.call(space);
    }
}

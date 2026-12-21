package net.sevenstars.middleearth.mixin.mines;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.world.gen.StructureWeightSampler;
import net.sevenstars.middleearth.features.generation.caves.LongbeardMine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// The fortress's terrain adaptation beards and carves around its rigid pieces; mine pieces sit in solid rock and are left out
@Mixin(StructureWeightSampler.class)
public abstract class MineBeardMixin {
    @WrapOperation(method = "createStructureWeightSampler", at = @At(value = "INVOKE", target = "Lnet/minecraft/structure/pool/StructurePoolElement;getProjection()Lnet/minecraft/structure/pool/StructurePool$Projection;"))
    private static StructurePool.Projection middleearth$skipMines(StructurePoolElement element, Operation<StructurePool.Projection> original) {
        return LongbeardMine.isMineElement(element) ? StructurePool.Projection.TERRAIN_MATCHING : original.call(element);
    }
}

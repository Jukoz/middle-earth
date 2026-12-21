package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.features.generation.gen.structure.StructureFit;
import net.sevenstars.middleearth.features.generation.gen.structure.StructureWater;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(Structure.class)
public abstract class StructureMixin {
    @WrapOperation(method = "createStructureStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/gen/structure/Structure;getValidStructurePosition(Lnet/minecraft/world/gen/structure/Structure$Context;)Ljava/util/Optional;"))
    private Optional<Structure.StructurePosition> middleEarth$keepOffWater(Structure self, Structure.Context context, Operation<Optional<Structure.StructurePosition>> original) {
        return StructureFit.place(self, context, planned -> StructureWater.keepOffWater(planned, original.call(self, planned)));
    }
}

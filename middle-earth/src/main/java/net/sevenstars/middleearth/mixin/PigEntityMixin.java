package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.Difficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PigEntity.class)
public class PigEntityMixin {
    // On Peaceful the lightning only hurts the pig and doesn't turn it into a zombified piglin
    @WrapOperation(method = "onStruckByLightning", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/world/ServerWorld;getDifficulty()Lnet/minecraft/world/Difficulty;"))
    private Difficulty preventPiglinConversion(ServerWorld world, Operation<Difficulty> original) {
        return DimensionRegistryME.isInMiddleEarth(world) ? Difficulty.PEACEFUL : original.call(world);
    }
}

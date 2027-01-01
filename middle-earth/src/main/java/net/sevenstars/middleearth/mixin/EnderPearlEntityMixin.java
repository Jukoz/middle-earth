package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.world.World;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnderPearlEntity.class)
public class EnderPearlEntityMixin {
    // It would pull them out of limbo before they have picked a faction
    @ModifyReturnValue(method = "canTeleportEntityTo", at = @At("RETURN"))
    private static boolean stayInLimbo(boolean original, Entity owner, World world) {
        return original && !DimensionRegistryME.isInLimbo(owner.getEntityWorld());
    }
}

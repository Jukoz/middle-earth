package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import net.sevenstars.middleearth.client.render.EntityLod;
import net.sevenstars.middleearth.client.render.EntityLodHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Entity LOD: each render state gets its entity's detail tier from its on-screen size
@Mixin(EntityRenderer.class)
public abstract class EntityLodTierMixin<T extends Entity, S extends EntityRenderState> {
    @Inject(method = "getAndUpdateRenderState", at = @At("RETURN"))
    private void middleearth$tier(T entity, float tickProgress, CallbackInfoReturnable<S> cir) {
        S state = cir.getReturnValue();
        EntityLodHolder holder = (EntityLodHolder) entity;
        int tier = EntityLod.tier(holder.middleearth$lod(), state.height, state.squaredDistanceToCamera);
        holder.middleearth$setLod(tier);
        ((EntityLodHolder) state).middleearth$setLod(tier);
    }
}

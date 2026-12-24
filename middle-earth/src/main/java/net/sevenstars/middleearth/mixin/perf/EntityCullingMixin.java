package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.entity.Entity;
import net.sevenstars.middleearth.client.render.EntityCulling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Entity culling: entities in sections the camera can't see into, or behind the terrain on screen, are skipped before
// their state is built
@Mixin(WorldRenderer.class)
public abstract class EntityCullingMixin {
    @WrapOperation(method = "fillEntityRenderStates", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/entity/EntityRenderManager;shouldRender(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/Frustum;DDD)Z"))
    private boolean middleearth$cullHidden(EntityRenderManager manager, Entity entity, Frustum frustum, double x, double y, double z, Operation<Boolean> original) {
        return original.call(manager, entity, frustum, x, y, z) && EntityCulling.visible((WorldRenderer) (Object) this, manager, entity, x, y, z);
    }
}

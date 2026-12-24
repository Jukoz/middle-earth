package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// the renderer's own culling answers, for Hi-Z: the box it draws within, whether it may be culled, and name labels
@Mixin(EntityRenderer.class)
public interface EntityRendererInvoker {
    @Invoker("getBoundingBox")
    Box middleearth$renderBox(Entity entity);

    @Invoker("canBeCulled")
    boolean middleearth$canBeCulled(Entity entity);

    @Invoker("hasLabel")
    boolean middleearth$hasLabel(Entity entity, double squaredDistance);
}

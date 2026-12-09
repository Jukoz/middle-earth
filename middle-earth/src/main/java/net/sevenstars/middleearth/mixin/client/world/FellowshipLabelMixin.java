package net.sevenstars.middleearth.mixin.client.world;

import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.sevenstars.middleearth.features.world.fellowship.client.ClientFellowship;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The fellowship icon one line above a fellow member's name tag; the name itself is left as it is
@Mixin(PlayerEntityRenderer.class)
public class FellowshipLabelMixin {
    private static final float LINE = 9.0F * 1.15F * 0.025F;

    @Inject(method = "renderLabelIfPresent(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;pop()V"))
    private void me$fellowshipIcon(PlayerEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
        if (state.displayName == null || state.nameLabelPos == null || !ClientFellowship.isFellowEntity(state.id))
            return;
        matrices.translate(0.0F, LINE, 0.0F);
        queue.submitLabel(matrices, state.nameLabelPos, 0, ClientFellowship.ICON, !state.sneaking, state.light, state.squaredDistanceToCamera, camera);
    }
}

package net.sevenstars.middleearth.mixin.smithing;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.sevenstars.middleearth.features.smithing.client.CrucibleCarryPose;
import net.sevenstars.middleearth.features.smithing.client.TongsPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Third person: the tongs arm takes the grip or heating pose, both arms the crucible-carrying one. Runs after the other arm mixins so it has the last word. */
@Mixin(value = PlayerEntityModel.class, priority = 1100)
public class TongsArmMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"))
    private void middleearth$tongsArm(PlayerEntityRenderState state, CallbackInfo ci) {
        TongsPose.State pose = ((FabricRenderState) state).getData(TongsPose.POSE);
        if (pose != null) TongsPose.poseArm((BipedEntityModel<?>) (Object) this, pose);
        if (Boolean.TRUE.equals(((FabricRenderState) state).getData(CrucibleCarryPose.CARRY))) {
            Float pour = ((FabricRenderState) state).getData(CrucibleCarryPose.POUR);
            CrucibleCarryPose.poseArms((BipedEntityModel<?>) (Object) this, pour == null ? 0 : pour);
        }
    }
}

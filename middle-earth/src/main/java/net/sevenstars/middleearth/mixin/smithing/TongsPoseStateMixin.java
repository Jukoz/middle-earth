package net.sevenstars.middleearth.mixin.smithing;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.PlayerLikeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import net.sevenstars.middleearth.features.smithing.client.CrucibleCarryPose;
import net.sevenstars.middleearth.features.smithing.client.TongsPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Puts each player's tongs pose (if any) in their render state, for TongsArmMixin. A gripping hand's tongs are
 *  drawn on the anvil instead, so that hand is emptied here. */
@Mixin(PlayerEntityRenderer.class)
public class TongsPoseStateMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/PlayerLikeEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V",
            at = @At("TAIL"))
    private void middleearth$tongsPoseState(PlayerLikeEntity entity, PlayerEntityRenderState state, float tickProgress, CallbackInfo ci) {
        TongsPose.State pose = entity instanceof PlayerEntity player ? TongsPose.of(player, tickProgress) : null;
        ((FabricRenderState) state).setData(TongsPose.POSE, pose);
        ((FabricRenderState) state).setData(CrucibleCarryPose.CARRY, entity instanceof PlayerEntity player && CrucibleCarryPose.carrying(player) ? Boolean.TRUE : null);
        ((FabricRenderState) state).setData(CrucibleCarryPose.POUR, entity instanceof PlayerEntity player ? CrucibleCarryPose.pour(player, tickProgress) : null);
        if (pose != null && pose.kind() == TongsPose.Kind.GRIP) {
            (pose.arm() == Arm.LEFT ? state.leftHandItemState : state.rightHandItemState).clear();
        }
    }
}

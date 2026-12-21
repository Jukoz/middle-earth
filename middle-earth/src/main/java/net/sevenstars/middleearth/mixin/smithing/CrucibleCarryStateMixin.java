package net.sevenstars.middleearth.mixin.smithing;

import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.sevenstars.middleearth.features.smithing.client.CrucibleCarryPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Third person: a player carrying a crucible two-handed shows nothing in the off hand. */
@Mixin(ArmedEntityRenderState.class)
public class CrucibleCarryStateMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private static void middleearth$hideOffHandWhileCarrying(LivingEntity entity, ArmedEntityRenderState state, ItemModelManager models,
                                                             float tickProgress, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity player) || !CrucibleCarryPose.carrying(player)) return;
        if (state.mainArm == Arm.RIGHT) {
            state.leftHandItemState.clear();
            state.leftHandItem = ItemStack.EMPTY;
        } else {
            state.rightHandItemState.clear();
            state.rightHandItem = ItemStack.EMPTY;
        }
    }
}

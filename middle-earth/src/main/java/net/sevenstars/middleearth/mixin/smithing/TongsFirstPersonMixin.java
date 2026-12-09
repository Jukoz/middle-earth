package net.sevenstars.middleearth.mixin.smithing;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilEntityRenderer;
import net.sevenstars.middleearth.features.smithing.client.TongsPose;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person: heating tongs move in toward the middle of the screen, inside vanilla's own push/pop, held by the
 *  bare arm. Gripping tongs are not drawn in the hand at all; the anvil draws them on the piece, out to the bare arm. */
@Mixin(HeldItemRenderer.class)
public class TongsFirstPersonMixin {
    @Inject(method = "renderFirstPersonItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"))
    private void middleearth$tongsFirstPerson(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                              float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                              OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        if (!RefineryTongsItem.isTongs(item)) return;
        TongsPose.State pose = TongsPose.of(player, tickProgress);
        Arm arm = TongsPose.arm(player, hand);
        if (pose != null && pose.arm() == arm) TongsPose.firstPerson(matrices, pose, TongsPose.display(player, item, arm));
    }

    /** Heating or gripping tongs are held by a bare arm; vanilla only draws the arm for an empty hand. */
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void middleearth$tongsArm(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                      float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                      OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        if (!RefineryTongsItem.isTongs(item) || player.isInvisible()) return;
        TongsPose.State pose = TongsPose.of(player, tickProgress);
        Arm arm = TongsPose.arm(player, hand);
        if (pose == null || pose.arm() != arm) return;
        matrices.push();
        Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        if (TongsPose.firstPersonArm(matrices, pose, camera, ShapingAnvilEntityRenderer.ownGripEnd, TongsPose.display(player, item, arm))) {
            ((HeldItemRendererInvoker) (Object) this).middleearth$renderArmHoldingItem(matrices, queue, light, 0F, swingProgress, arm);
        }
        matrices.pop();
    }

    @WrapWithCondition(method = "renderFirstPersonItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"))
    private boolean middleearth$hideGrippedTongs(HeldItemRenderer self, LivingEntity entity, ItemStack stack, ItemDisplayContext context,
                                                 MatrixStack matrices, OrderedRenderCommandQueue queue, int light) {
        if (!(entity instanceof PlayerEntity player) || !RefineryTongsItem.isTongs(stack) || !TongsPose.gripping(player)) return true;
        Arm arm = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND ? Arm.LEFT : Arm.RIGHT;
        return arm != TongsPose.gripArm(player);
    }
}

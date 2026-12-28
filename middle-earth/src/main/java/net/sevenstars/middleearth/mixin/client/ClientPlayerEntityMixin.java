package net.sevenstars.middleearth.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.HitResult;
import net.sevenstars.middleearth.client.TrollRiderCamera;
import net.sevenstars.middleearth.entity.beasts.cave_troll.RiderSwing;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void freezeInLimbo(CallbackInfo ci) {
        if(DimensionRegistryME.isInLimbo(((ClientPlayerEntity)(Object)this).getEntityWorld()))
            ci.cancel();
    }

    @Inject(method = "getCrosshairTarget(FLnet/minecraft/entity/Entity;)Lnet/minecraft/util/hit/HitResult;", at = @At("HEAD"), cancellable = true)
    private void targetAlongTrollCamera(float tickProgress, Entity camera, CallbackInfoReturnable<HitResult> cir) {
        if(TrollRiderCamera.isActive(MinecraftClient.getInstance())) {
            ClientPlayerEntity player = (ClientPlayerEntity)(Object)this;
            HitResult target = TrollRiderCamera.findCrosshairTarget(camera, player.getBlockInteractionRange(), player.getEntityInteractionRange(), tickProgress);
            if(target != null) {
                cir.setReturnValue(target);
            }
        }
    }

    // A held spear's attack range would aim at the rider's own troll, so steering riders target like an empty hand
    @WrapOperation(method = "getCrosshairTarget(FLnet/minecraft/entity/Entity;)Lnet/minecraft/util/hit/HitResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;get(Lnet/minecraft/component/ComponentType;)Ljava/lang/Object;"))
    private Object ignoreHeldAttackRangeForTroll(ItemStack stack, ComponentType<?> type, Operation<Object> original) {
        if(RiderSwing.ignoresHeldComponent(type) && RiderSwing.isSteeringTroll((ClientPlayerEntity)(Object)this)) {
            return null;
        }
        return original.call(stack, type);
    }
}

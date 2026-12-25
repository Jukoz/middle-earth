package net.sevenstars.middleearth.mixin.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.entity.beasts.cave_troll.RiderSwing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Environment(EnvType.CLIENT)
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Shadow
    public ClientPlayerEntity player;

    @WrapOperation(method = "doAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;get(Lnet/minecraft/component/ComponentType;)Ljava/lang/Object;"))
    private Object ignoreHeldWeaponForTroll(ItemStack stack, ComponentType<?> type, Operation<Object> original) {
        if(RiderSwing.ignoresHeldComponent(type) && this.player != null && RiderSwing.isSteeringTroll(this.player)) {
            return null;
        }
        return original.call(stack, type);
    }
}

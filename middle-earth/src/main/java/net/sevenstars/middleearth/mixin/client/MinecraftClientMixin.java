package net.sevenstars.middleearth.mixin.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.world.ClientWorld;
import net.sevenstars.middleearth.config.ClientConfigME;
import net.sevenstars.middleearth.entity.beasts.cave_troll.RiderSwing;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Shadow @Final
    public GameOptions options;

    @Shadow
    public ClientPlayerEntity player;

    @Inject(method = "setWorld(Lnet/minecraft/client/world/ClientWorld;Z)V", at = @At("HEAD"))
    private void resetGlintInNether(ClientWorld world, boolean stopSounds, CallbackInfo ci) {
        if (ClientConfigME.DISABLE_GLINT && world != null && DimensionRegistryME.isInMiddleEarth(world)) {
            this.options.getGlintStrength().setValue(0.0);
        }
    }

    @WrapOperation(method = "doAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;get(Lnet/minecraft/component/ComponentType;)Ljava/lang/Object;"))
    private Object ignoreHeldWeaponForTroll(ItemStack stack, ComponentType<?> type, Operation<Object> original) {
        if(RiderSwing.ignoresHeldComponent(type) && this.player != null && RiderSwing.isSteeringTroll(this.player)) {
            return null;
        }
        return original.call(stack, type);
    }
}

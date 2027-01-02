package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.sevenstars.middleearth.item.utils.ArtefactDurability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
public class ItemStackMixin {

    // Fabric's customDamage misses the damage Lunge does
    @ModifyVariable(method = "onDurabilityChange", at = @At("HEAD"), argsOnly = true)
    private int surviveBreaking(int damage) {
        ItemStack stack = (ItemStack)(Object)this;
        return ArtefactDurability.survivesBreaking(stack) ? Math.min(damage, stack.getMaxDamage() - 1) : damage;
    }

    @ModifyVariable(method = {"applyAttributeModifier", "applyAttributeModifiers"}, at = @At("STORE"))
    private AttributeModifiersComponent weakenWhenBroken(AttributeModifiersComponent modifiers) {
        return ArtefactDurability.isBroken((ItemStack)(Object)this) ? ArtefactDurability.getBrokenModifiers(modifiers) : modifiers;
    }

    @ModifyReturnValue(method = "getMiningSpeedMultiplier", at = @At("RETURN"))
    private float mineSlowlyWhenBroken(float speed) {
        return ArtefactDurability.isBroken((ItemStack)(Object)this) ? Math.min(speed, 1.0f) : speed;
    }

    @ModifyReturnValue(method = "isItemBarVisible", at = @At("RETURN"))
    private boolean hideBarWhenBroken(boolean visible) {
        return visible && !ArtefactDurability.isBroken((ItemStack)(Object)this);
    }

    @Inject(method = "inventoryTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/Item;inventoryTick(Lnet/minecraft/item/ItemStack;Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/EquipmentSlot;)V"))
    private void restoreLostComponents(World world, Entity entity, EquipmentSlot slot, CallbackInfo ci) {
        ArtefactDurability.restoreLostComponents((ItemStack)(Object)this);
    }
}

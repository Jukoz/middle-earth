package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.*;
import net.minecraft.entity.attribute.AttributeContainer;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket;
import net.minecraft.network.packet.s2c.play.RemoveEntityStatusEffectS2CPacket;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.enchantments.EnchantmentsME;
import net.sevenstars.middleearth.entity.EntityAttributesME;
import net.sevenstars.middleearth.entity.npcs.NpcEntity;
import net.sevenstars.middleearth.item.utils.TwoHandedItems;
import net.sevenstars.middleearth.statusEffects.StatusEffectRegistryME;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.Map;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {
    @Shadow @Final protected EntityEquipment equipment;

    @Shadow @Final private Map<RegistryEntry<StatusEffect>, StatusEffectInstance> activeStatusEffects;

    @Shadow public abstract ItemStack getEquippedStack(EquipmentSlot slot);

    @Shadow public abstract ItemStack getStackInHand(Hand hand);

    @Shadow public abstract boolean hasStatusEffect(RegistryEntry<StatusEffect> effect);

    @Shadow public abstract @NotNull ItemStack getWeaponStack();

    @Shadow
    protected abstract float getMovementSpeed(float slipperiness);

    public LivingEntityMixin(EntityType<?> type, World world) {
        super(type, world);
    }

    @Shadow public abstract AttributeContainer getAttributes();

    @Inject(method = "createLivingAttributes", at = @At("RETURN"))
    private static void addDetectionRange(CallbackInfoReturnable<DefaultAttributeContainer.Builder> cir) {
        cir.getReturnValue().add(EntityAttributesME.DETECTION_RANGE);
    }

    // Subtracted, not multiplied, so Stealthy Trail stays as strong while sneaking
    @ModifyReturnValue(method = "getAttackDistanceScalingFactor", at = @At("RETURN"))
    private double applyDetectionRange(double original) {
        if(!this.getAttributes().hasAttribute(EntityAttributesME.DETECTION_RANGE)) return original;
        return original - (1.0 - this.getAttributes().getValue(EntityAttributesME.DETECTION_RANGE));
    }

    @Inject(method = "getEquippedStack", at = @At("HEAD"), cancellable = true)
    public void getEquippedStack(EquipmentSlot slot, CallbackInfoReturnable<ItemStack> cir) {
        if (slot != EquipmentSlot.OFFHAND) return;
        if (TwoHandedItems.isTwoHanded(this.equipment.get(EquipmentSlot.MAINHAND))
                || TwoHandedItems.isTwoHanded(this.equipment.get(EquipmentSlot.OFFHAND))) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }

    // A dispenser puts the item in the real slot, so it must not see the hidden off-hand item as empty
    @WrapOperation(method = "canEquipFromDispenser", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getEquippedStack(Lnet/minecraft/entity/EquipmentSlot;)Lnet/minecraft/item/ItemStack;"))
    private ItemStack realSlotForDispensers(LivingEntity entity, EquipmentSlot slot, Operation<ItemStack> original) {
        return this.equipment.get(slot);
    }

    @ModifyVariable(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z",
            at = @At("HEAD"), index = 1, argsOnly = true)
    public final StatusEffectInstance addStatusEffect(StatusEffectInstance effect) {
        if(effect.getEffectType().value().getCategory().equals(StatusEffectCategory.HARMFUL)) {
            float ailmentLevel = 0;
            World world = this.getEntityWorld();
            ailmentLevel += getAilmentProtectionLevel(this.getEquippedStack(EquipmentSlot.HEAD), world);
            ailmentLevel += getAilmentProtectionLevel(this.getEquippedStack(EquipmentSlot.CHEST), world);
            ailmentLevel += getAilmentProtectionLevel(this.getEquippedStack(EquipmentSlot.LEGS), world);
            ailmentLevel += getAilmentProtectionLevel(this.getEquippedStack(EquipmentSlot.FEET), world);
            if(ailmentLevel > 0) {
                float scale = 0.08f * ailmentLevel;
                scale = 1 - Math.min(0.8f, scale);
                effect = effect.withScaledDuration(scale);
            }
        }
        return effect;
    }

    // Vanilla only tells the affected player and riders, but everybody nearby needs this effect for the restrained pose
    @Inject(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z", at = @At("TAIL"))
    public final void addStatusEffect(StatusEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
        if(this.getEntityWorld() instanceof ServerWorld world && effect.getEffectType().equals(StatusEffectRegistryME.RESTRAINED)) {
            world.getChunkManager().sendToOtherNearbyPlayers(this, new EntityStatusEffectS2CPacket(this.getId(), this.activeStatusEffects.get(effect.getEffectType()), false));
        }
    }

    @Inject(method = "onStatusEffectsRemoved", at = @At("TAIL"))
    private void onStatusEffectsRemoved(Collection<StatusEffectInstance> effects, CallbackInfo ci) {
        for(StatusEffectInstance effect : effects) {
            if(effect.getEffectType().equals(StatusEffectRegistryME.RESTRAINED)) {
                ((ServerWorld) this.getEntityWorld()).getChunkManager().sendToOtherNearbyPlayers(this, new RemoveEntityStatusEffectS2CPacket(this.getId(), effect.getEffectType()));
            }
        }
    }

    private static int getAilmentProtectionLevel(ItemStack itemStack, World world) {
        int level = 0;
        RegistryEntry<Enchantment> enchantmentRegistryEntry = world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT)
                .getOptional(EnchantmentsME.AILMENT_PROTECTION).orElseThrow();
        boolean hasEnchant = itemStack.getEnchantments().getEnchantments().contains(enchantmentRegistryEntry);
        if(hasEnchant) {
            level = EnchantmentHelper.getLevel(enchantmentRegistryEntry, itemStack);
        }
        return level;
    }

    @Inject(at = @At("HEAD"), method = "drop")
    protected void drop(ServerWorld world, DamageSource damageSource, CallbackInfo callbackInfo) {
        if(getControllingPassenger() != null && getControllingPassenger() instanceof NpcEntity){
            this.equipment.clear();
        }
    }

    @Inject(method = "getMovementSpeed()F", at = @At("RETURN"), cancellable = true)
    private void getMovementSpeed(CallbackInfoReturnable<Float> cir) {
        if(getControllingPassenger() != null && getControllingPassenger() instanceof NpcEntity npcEntity){
            float currentValue = cir.getReturnValue();
            float fightingModifier = 1f;
            if(getControllingPassenger().getVehicle() instanceof HorseEntity){
                currentValue = 0.5f;
                fightingModifier = 2f;
            }
            cir.setReturnValue(npcEntity.isFighting() ? Math.max(currentValue * fightingModifier, 0.5f) : Math.max(currentValue, 0.25f));
        }
    }
    @WrapOperation(method = "applyClimbingSpeed", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockState;isOf(Lnet/minecraft/block/Block;)Z", ordinal = 0))
    private boolean ScaffoldingDescendLogic(BlockState state, Block block, Operation<Boolean> original) {
        return original.call(state, block)
                || block == Blocks.SCAFFOLDING && state.isOf(DecorativeBlockRegistryME.REINFORCED_SCAFFOLDING);
    }

}

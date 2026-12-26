package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.component.type.AttackRangeComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.sevenstars.middleearth.enchantments.EnchantmentsME;
import net.sevenstars.middleearth.item.items.weapons.CustomDaggerWeaponItem;
import net.sevenstars.middleearth.utils.IEntityDataSaver;
import net.sevenstars.middleearth.utils.PlayerMovementData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntity;
import net.sevenstars.middleearth.entity.beasts.cave_troll.RiderSwing;
import net.sevenstars.middleearth.entity.EntityAttributesME;
import net.sevenstars.middleearth.utils.PlayerUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin extends LivingEntity {

    @Shadow public abstract ItemCooldownManager getItemCooldownManager();

    @Shadow public abstract PlayerInventory getInventory();

    @Shadow protected float damageTiltYaw;
    int climbDistance = 0;
    //TODO Shield stuff broken, most likely because of new data comps
    //@Shadow protected abstract void takeShieldHit(LivingEntity attacker);

    //@Shadow public abstract boolean canUseSlot(EquipmentSlot slot);

    protected PlayerEntityMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    @ModifyVariable(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;beforePlayerAttack()V",
    shift = At.Shift.AFTER), ordinal = 0)
    public float attack(float damage, Entity target) {
        float newDamage = damage;
        ItemStack mainStack = getMainHandStack();
        // This also runs on the client, and a server without the mod doesn't have the enchantment
        boolean hasEnchant = getEntityWorld().getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT)
                .getOptional(EnchantmentsME.FIRST_STRIKE).map(entry -> EnchantmentHelper.getLevel(entry, mainStack) > 0).orElse(false);
        if(hasEnchant) {
            if(target instanceof LivingEntity livingEntity) {
                float healthRatio = livingEntity.getHealth() / livingEntity.getMaxHealth();
                if(healthRatio > 0.9f) {
                    newDamage *= 1.5f;
                }
            }
        }
        if(mainStack.getItem() instanceof CustomDaggerWeaponItem) { // TODO config
            if(CustomDaggerWeaponItem.canBackStab(target, this)) {
                newDamage *= 1.75f;
            }
            if(CustomDaggerWeaponItem.canSneakAttack(mainStack)) {
                newDamage *= 1.5f;
            }
        }
        return newDamage;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    public void tick(CallbackInfo ci) {
        PlayerMovementData.addAFKTime((IEntityDataSaver) this,1);
    }

    @Inject(method = "travel", at = @At("HEAD"))
    public void travel(CallbackInfo ci, @Local Vec3d movementInput) {
        if(movementInput.length() > 0.01f) {
            PlayerMovementData.resetAFK((IEntityDataSaver) this);
        }
    }

    @Inject(method = "resetTicksSinceLastAttack", at = @At("HEAD"))
    public void resetTicksSinceLastAttack(CallbackInfo ci) {
        PlayerMovementData.resetAFK((IEntityDataSaver) this);
    }

    // While steering a cave troll the troll does the hitting
    @Inject(method = "getAttackCooldownProgressPerTick", at = @At("HEAD"), cancellable = true)
    private void useTrollSwingCooldown(CallbackInfoReturnable<Float> cir) {
        CaveTrollEntity troll = RiderSwing.steeredTroll((PlayerEntity)(Object)this);
        if(troll != null) {
            cir.setReturnValue(RiderSwing.cooldownTicks(troll));
        }
    }

    // Prevent a held spear from stopping a swing on a troll
    @Inject(method = "isBelowMinimumAttackCharge", at = @At("HEAD"), cancellable = true)
    private void ignoreHeldMinimumChargeForTroll(ItemStack stack, int baseTime, CallbackInfoReturnable<Boolean> cir) {
        if(RiderSwing.isSteeringTroll((PlayerEntity)(Object)this)) {
            cir.setReturnValue(false);
        }
    }

    // Make sure driver's held item does not change attack range on a troll
    @Override
    public AttackRangeComponent getAttackRange() {
        return RiderSwing.isSteeringTroll((PlayerEntity)(Object)this) ? AttackRangeComponent.defaultForEntity(this) : super.getAttackRange();
    }

    // Switching hotbar slots doesn't restart the troll's swing
    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;resetTicksSince()V"))
    private boolean keepTrollSwingOnItemSwitch(PlayerEntity player) {
        return !RiderSwing.isSteeringTroll(player);
    }
    
    @Inject(method = "createPlayerAttributes", require = 1, allow = 1, at = @At("RETURN"))
    private static void createPlayerAttributesInject(final CallbackInfoReturnable<DefaultAttributeContainer.Builder> info){
        info.getReturnValue().add(EntityAttributesME.POWDERED_SNOW_IMMUNITY);
        info.getReturnValue().add(EntityAttributesME.DELVERS_FEAR_STRENGTH);
        info.getReturnValue().add(EntityAttributesME.CLIMBING_STRENGTH);
        info.getReturnValue().add(EntityAttributesME.DETECTION_RANGE);

    }

    @Inject(method = "isClimbing", at = @At("HEAD"), cancellable = true)
    private void isClimbingInject(CallbackInfoReturnable<Boolean> cir) {
        if ((LivingEntity)this instanceof PlayerEntity entity){
            if(entity.getAbilities().flying) return;
            if(!entity.isTouchingWater() && !entity.isOnGround() && PlayerUtil.isAgainstWall(entity)){
                climbDistance += 1;
                if(climbDistance < entity.getAttributeValue(EntityAttributesME.CLIMBING_STRENGTH)){
                    cir.setReturnValue(true);
                }
            } else if(entity.isOnGround()){
                climbDistance = 0;
            }
        }
    }
}

package net.sevenstars.middleearth.item.items.weapons;

import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.UseCooldownComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolMaterial;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.SneakAttackDataComponent;
import net.sevenstars.middleearth.item.utils.WeaponTypesME;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2f;
import org.joml.Vector3f;

public class CustomDaggerWeaponItem extends ReachWeaponItem {
    public static final Identifier ENTITY_INTERACTION_RANGE_MODIFIER_ID = Identifier.of(MiddleEarth.MOD_ID, "entity_interaction_range");
    private static final int SNEAK_ATTACK_TIME = 40;
    // TODO config
    private static final float BACK_STAB_MULTIPLIER = 1.75f;
    private static final float SNEAK_ATTACK_MULTIPLIER = 1.5f;

    public CustomDaggerWeaponItem(ToolMaterial toolMaterial, Item.Settings settings) {
        super(toolMaterial, WeaponTypesME.DAGGER, settings);
        this.type = WeaponTypesME.DAGGER;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerWorld world, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, world, entity, slot);
        if(entity instanceof PlayerEntity playerEntity) {
            int timer = 0;
            SneakAttackDataComponent sneakAttackDataComponent = stack.get(DataComponentTypesME.SNEAK_ATTACK_DATA);
            if(sneakAttackDataComponent != null) timer = sneakAttackDataComponent.timer();

            if(playerEntity.isSneaking()) {
                stack.set(DataComponentTypesME.SNEAK_ATTACK_DATA, new SneakAttackDataComponent(Math.min(timer + 1, SNEAK_ATTACK_TIME)));
            } else {
                stack.set(DataComponentTypesME.SNEAK_ATTACK_DATA, new SneakAttackDataComponent(0));
            }
        }
    }

    // The sneak timer changes every tick, which would restart block breaking every tick
    @Override
    public boolean allowContinuingBlockBreaking(PlayerEntity player, ItemStack oldStack, ItemStack newStack) {
        return ItemStack.shouldSkipHandAnimationOnSwap(oldStack, newStack, ComponentType::skipsHandAnimation);
    }

    @Override
    public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.postHit(stack, target, attacker);
        SneakAttackDataComponent sneakAttackDataComponent = stack.get(DataComponentTypesME.SNEAK_ATTACK_DATA);
        if(sneakAttackDataComponent != null) stack.set(DataComponentTypesME.SNEAK_ATTACK_DATA, new SneakAttackDataComponent(0));
    }

    public static float modifyDamage(LivingEntity attacker, Entity target, float damage) {
        ItemStack stack = attacker.getMainHandStack();
        if(!(stack.getItem() instanceof CustomDaggerWeaponItem)) {
            return damage;
        }
        if(canBackStab(target, attacker)) {
            damage *= BACK_STAB_MULTIPLIER;
        }
        if(canSneakAttack(stack)) {
            damage *= SNEAK_ATTACK_MULTIPLIER;
        }
        return damage;
    }

    public static boolean canSneakAttack(ItemStack stack) {
        SneakAttackDataComponent sneakAttackDataComponent = stack.get(DataComponentTypesME.SNEAK_ATTACK_DATA);
        if(sneakAttackDataComponent != null) {
            int timer = sneakAttackDataComponent.timer();
            return (timer >= SNEAK_ATTACK_TIME);
        } else return false;
    }

    private static boolean canBackStab(Entity target, Entity attacker) {
        Vector2f direction = new Vector2f((float) target.getRotationVector().x, (float) target.getRotationVector().z).normalize();
        Vector3f attackerPosDifference = target.getEntityPos().add(attacker.getEntityPos().multiply(-1)).toVector3f();
        Vector2f attackerDirection = new Vector2f(attackerPosDifference.x, attackerPosDifference.z).normalize();
        float dotProduct = direction.dot(attackerDirection);
        return dotProduct > 0.1f;
    }
}

package net.sevenstars.middleearth.enchantments;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;

public class Beheading {

    public static void afterKill(ServerWorld world, Entity entity, LivingEntity killedEntity, DamageSource damageSource) {
        if (entity instanceof PlayerEntity killer && killedEntity instanceof PlayerEntity victim
                && EnchantmentsME.getLevel(world, EnchantmentsME.BEHEADING, killer.getMainHandStack()) > 0) {
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            head.set(DataComponentTypes.PROFILE, ProfileComponent.ofStatic(victim.getGameProfile()));
            victim.dropStack(world, head);
        }
    }
}

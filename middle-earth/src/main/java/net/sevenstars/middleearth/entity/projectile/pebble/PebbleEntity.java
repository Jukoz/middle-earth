package net.sevenstars.middleearth.entity.projectile.pebble;

import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.entity.projectile.AbstractProjectileEntity;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.world.World;

public class PebbleEntity extends AbstractProjectileEntity {
    public PebbleEntity(EntityType<? extends PebbleEntity> entityType, World world) {
        super(entityType, world);
    }

    public PebbleEntity(World world, LivingEntity owner, float dmg) {
        super(EntitiesME.PEBBLE, owner, world, new ItemStack(ResourceItemsME.PEBBLE));
        this.setDamage(dmg);
    }

    protected Item getDefaultItem() {
        return ResourceItemsME.PEBBLE;
    }
}

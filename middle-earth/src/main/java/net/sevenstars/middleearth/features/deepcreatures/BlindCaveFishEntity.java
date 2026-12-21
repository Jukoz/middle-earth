package net.sevenstars.middleearth.features.deepcreatures;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CodEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

// Pale, eyeless cod of the deep lakes: schools like cod, buckets into its own bucket.
public class BlindCaveFishEntity extends CodEntity {
    public BlindCaveFishEntity(EntityType<? extends CodEntity> type, World world) {
        super(type, world);
    }

    @Override
    public ItemStack getBucketItem() {
        return new ItemStack(DeepCreatures.BLIND_CAVE_FISH_BUCKET);
    }

    @Override
    public int getMaxGroupSize() {
        return 6;
    }
}

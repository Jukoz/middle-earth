package net.sevenstars.middleearth.features.smithing.item;

import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolMaterial;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.item.utils.ItemSettingsME;

public class SmithingHammerItem extends Item {

    public SmithingHammerItem(Settings settings, ToolMaterial material, float speed) {
        super(settings.maxCount(1).attributeModifiers(ItemSettingsME.createAttackSpeedModifiers(speed)).maxDamage(material.durability())
                .repairable(material.repairItems()));
    }

    @Override
    public boolean canMine(ItemStack stack, BlockState state, World world, BlockPos pos, LivingEntity user) {
        return !user.isInCreativeMode();
    }
}

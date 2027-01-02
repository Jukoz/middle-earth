package net.sevenstars.middleearth.features.smithing.block.shapingAnvil.stoneanvil;

import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.trim.ArmorTrimMaterial;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilBlockEntity;

public class StoneAnvilBlockEntity extends ShapingAnvilBlockEntity {

    public StoneAnvilBlockEntity(BlockPos pos, BlockState state) {
        super(SmithingBlockEntities.STONE_ANVIL, pos, state);
    }

    public StoneAnvilBlockEntity(BlockEntityType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected boolean canShape(ItemStack input) {
        RegistryKey<ArmorTrimMaterial> material = getMaterial(input);
        // Unknown metal is allowed
        if (material == null) return true;
        return material.equals(MetalTypes.BRONZE.getTrimMaterial()) ||
                material.equals(MetalTypes.CRUDE.getTrimMaterial()) ||
                material.equals(MetalTypes.IRON.getTrimMaterial());
    }
}

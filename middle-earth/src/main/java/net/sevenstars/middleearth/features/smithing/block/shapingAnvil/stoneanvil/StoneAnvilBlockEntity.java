package net.sevenstars.middleearth.features.smithing.block.shapingAnvil.stoneanvil;

import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.trim.ArmorTrim;
import net.minecraft.item.equipment.trim.ArmorTrimMaterial;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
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
    public void bonk(ShapingAnvilBlockEntity entity, ServerWorld world, ItemStack tool) {
        ItemStack input = entity.getStack(0);

        ArmorTrim trim = input.get(DataComponentTypes.TRIM);
        if (trim != null){
            RegistryKey<ArmorTrimMaterial> material = trim.material().getKey().orElse(null);
            if (material != null &&
                    !material.equals(MetalTypes.BRONZE.getTrimMaterial()) &&
                    !material.equals(MetalTypes.CRUDE.getTrimMaterial()) &&
                    !material.equals(MetalTypes.IRON.getTrimMaterial())) {
                return;
            }
        }

        super.bonk(entity, world, tool);
    }
}

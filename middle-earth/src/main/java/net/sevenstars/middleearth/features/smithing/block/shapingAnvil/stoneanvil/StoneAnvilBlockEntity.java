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
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilBlockEntity;
import org.jetbrains.annotations.Nullable;

public class StoneAnvilBlockEntity extends ShapingAnvilBlockEntity {

    public StoneAnvilBlockEntity(BlockPos pos, BlockState state) {
        super(SmithingBlockEntities.STONE_ANVIL, pos, state);
    }

    public StoneAnvilBlockEntity(BlockEntityType type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void bonk(ShapingAnvilBlockEntity entity, ServerWorld world, ItemStack tool) {
        if (isTooHard(entity.getStack(0))) {
            world.playSound(null, pos, SoundEvents.BLOCK_DECORATED_POT_INSERT_FAIL, SoundCategory.BLOCKS, 1.0f, 1.0f);
            return;
        }

        super.bonk(entity, world, tool);
    }

    private static boolean isTooHard(ItemStack input) {
        RegistryKey<ArmorTrimMaterial> material = getMaterial(input);
        // No known metal, a part from /give for example
        if (material == null) return false;
        return !material.equals(MetalTypes.BRONZE.getTrimMaterial()) &&
                !material.equals(MetalTypes.CRUDE.getTrimMaterial()) &&
                !material.equals(MetalTypes.IRON.getTrimMaterial());
    }

    @Nullable
    private static RegistryKey<ArmorTrimMaterial> getMaterial(ItemStack input) {
        ArmorTrim trim = input.get(DataComponentTypes.TRIM);
        if (trim != null) return trim.material().getKey().orElse(null);

        MetalTypes metal = MetalTypes.fromIngotOrNugget(input);
        return metal == null ? null : metal.getTrimMaterial();
    }
}

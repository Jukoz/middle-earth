package net.sevenstars.middleearth.enchantments;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.PlantBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

// Set on farmland by an enchanted hoe, FarmlandBlockMixin adds the properties
public class FarmlandMarks {
    public static final BooleanProperty LASTING = BooleanProperty.of("lasting");
    public static final BooleanProperty FERTILE = BooleanProperty.of("fertile");

    private static final float EXTRA_GROWTH = 0.3f;

    public static void onTilled(World world, BlockPos pos, ItemStack hoe) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof FarmlandBlock) {
            world.setBlockState(pos, state
                    .with(LASTING, EnchantmentsME.getLevel(world, EnchantmentsME.GOOD_TILLED_EARTH, hoe) > 0)
                    .with(FERTILE, EnchantmentsME.getLevel(world, EnchantmentsME.GALADRIEL_GIFT, hoe) > 0), Block.NOTIFY_LISTENERS);
        }
    }

    // Farmland is ticked as often as the plant on it, so this is that much more growth for any plant
    public static void growPlantAbove(ServerWorld world, BlockPos pos, Random random) {
        BlockState plant = world.getBlockState(pos.up());
        if (random.nextFloat() < EXTRA_GROWTH && plant.getBlock() instanceof PlantBlock && plant.hasRandomTicks()) {
            plant.randomTick(world, pos.up(), random);
        }
    }
}

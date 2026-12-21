package net.sevenstars.middleearth.features.cooking.brew;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.event.GameEvent;
import net.sevenstars.middleearth.block.special.plants.StrawBerryBushBlock;

import java.util.function.Supplier;

/**
 * A wild fruiting bush (grapes, hops, beans): grows like the strawberry bush and gives its own fruit when picked. One with
 * seeds also drops a seed now and then when picked ripe, the only way to get those seeds.
 */
public class GrapeBushBlock extends StrawBerryBushBlock {
    private final Supplier<Item> fruit;
    private final @org.jetbrains.annotations.Nullable Supplier<Item> seeds;

    public GrapeBushBlock(Settings settings, Supplier<Item> fruit) {
        this(settings, fruit, null);
    }

    public GrapeBushBlock(Settings settings, Supplier<Item> fruit, @org.jetbrains.annotations.Nullable Supplier<Item> seeds) {
        super(settings);
        this.fruit = fruit;
        this.seeds = seeds;
    }

    @Override
    protected MapCodec<net.sevenstars.middleearth.block.special.plants.CustomPlantBlock> getCodec() {
        return createCodec(settings -> (net.sevenstars.middleearth.block.special.plants.CustomPlantBlock) new GrapeBushBlock(settings, fruit, seeds));
    }

    @Override
    public ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(fruit.get());
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        int age = state.get(AGE);
        boolean ripe = age == MAX_AGE;
        if (!ripe && player.getMainHandStack().isOf(Items.BONE_MEAL)) return ActionResult.PASS;
        if (age <= 1) return ActionResult.PASS;
        SweetBerryBushBlock.dropStack(world, pos, Dorwinion.picked(world, pos, new ItemStack(fruit.get(), 1 + world.random.nextInt(2) + (ripe ? 1 : 0))));
        if (seeds != null && ripe && world.random.nextInt(3) == 0) SweetBerryBushBlock.dropStack(world, pos, new ItemStack(seeds.get()));
        world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, 1.0F, 0.8F + world.random.nextFloat() * 0.4F);
        BlockState picked = state.with(AGE, 1);
        world.setBlockState(pos, picked, NOTIFY_LISTENERS);
        world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(player, picked));
        return ActionResult.SUCCESS;
    }
}

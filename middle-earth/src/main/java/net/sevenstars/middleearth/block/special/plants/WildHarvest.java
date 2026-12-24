package net.sevenstars.middleearth.block.special.plants;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

import java.util.function.Supplier;

/**
 * Right-click harvest for wild plants that keep growing after a picking: fruit is picked or leaves are snipped,
 * the plant stays in its picked look and fills out again after some minutes in the light.
 */
public final class WildHarvest {
    public static final BooleanProperty PICKED = BooleanProperty.of("picked");

    private final Supplier<Item> yield;
    private final int most;
    private final SoundEvent sound;

    private WildHarvest(Supplier<Item> yield, int most, SoundEvent sound) {
        this.yield = yield;
        this.most = most;
        this.sound = sound;
    }

    /** Fruit picked by hand: tomatoes, peppers, cucumbers. */
    public static WildHarvest fruit(Supplier<Item> yield, int most) {
        return new WildHarvest(yield, most, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES);
    }

    /** Leaves and tips snipped off: herbs, samphire, pipeweed. */
    public static WildHarvest snip(Supplier<Item> yield, int most) {
        return new WildHarvest(yield, most, SoundEvents.BLOCK_GROWING_PLANT_CROP);
    }

    /** Picks the plant at {@code pos} if it is full; {@code apply} writes the picked state (both halves of a tall plant). */
    public ActionResult pick(BlockState state, World world, BlockPos pos, PlayerEntity player, Runnable apply) {
        if (state.get(PICKED) || player.getMainHandStack().isOf(Items.BONE_MEAL)) {
            return ActionResult.PASS;
        }
        if (!world.isClient()) {
            Block.dropStack(world, pos, new ItemStack(yield.get(), 1 + world.random.nextInt(most)));
            world.playSound(null, pos, sound, SoundCategory.BLOCKS, 1.0F, 0.8F + world.random.nextFloat() * 0.4F);
            apply.run();
            world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(player, state.with(PICKED, true)));
        }
        return ActionResult.SUCCESS;
    }

    /** One chance in five per random tick, the pace of a sweet berry bush stage. */
    public static boolean regrows(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        return state.get(PICKED) && random.nextInt(5) == 0 && world.getBaseLightLevel(pos.up(), 0) >= 9;
    }
}

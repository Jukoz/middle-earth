package net.sevenstars.middleearth.enchantments;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.block.BlockState;
import net.minecraft.block.PlantBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.utils.BlockTagsME;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Farmland tilled with an enchanted hoe, kept by its chunk
public class FarmlandMarks {
    private static final float EXTRA_GROWTH = 0.3f;

    // Must be created during mod init, or saved chunks lose their marks
    private static final AttachmentType<Set<BlockPos>> LASTING = create("lasting_farmland");
    private static final AttachmentType<Set<BlockPos>> FERTILE = create("fertile_farmland");

    private static AttachmentType<Set<BlockPos>> create(String id) {
        return AttachmentRegistry.createPersistent(MiddleEarth.id(id), BlockPos.CODEC.listOf().xmap(Set::copyOf, List::copyOf));
    }

    public static boolean isLasting(World world, BlockPos pos, BlockState state) {
        // Dirt paths turn to dirt through the same code
        return state.isIn(BlockTagsME.FARMLANDS) && isMarked(world, pos, LASTING);
    }

    // Farmland is ticked as often as the plant on it, so this is that much more growth for any plant
    public static void growPlantAbove(ServerWorld world, BlockPos pos, Random random) {
        if (random.nextFloat() >= EXTRA_GROWTH || !isMarked(world, pos, FERTILE)) {
            return;
        }
        BlockState plant = world.getBlockState(pos.up());
        if (plant.getBlock() instanceof PlantBlock && plant.hasRandomTicks()) {
            plant.randomTick(world, pos.up(), random);
        }
    }

    public static void onTilled(World world, BlockPos pos, ItemStack hoe) {
        if (world.getBlockState(pos).isIn(BlockTagsME.FARMLANDS)) {
            // Also unmarks, as /fill can remove farmland without clearing it
            setMarked(world, pos, LASTING, EnchantmentsME.getLevel(world, EnchantmentsME.GOOD_TILLED_EARTH, hoe) > 0);
            setMarked(world, pos, FERTILE, EnchantmentsME.getLevel(world, EnchantmentsME.GALADRIEL_GIFT, hoe) > 0);
        }
    }

    public static void clear(World world, BlockPos pos) {
        setMarked(world, pos, LASTING, false);
        setMarked(world, pos, FERTILE, false);
    }

    private static boolean isMarked(World world, BlockPos pos, AttachmentType<Set<BlockPos>> type) {
        return world.getWorldChunk(pos).getAttachedOrElse(type, Set.of()).contains(pos);
    }

    private static void setMarked(World world, BlockPos pos, AttachmentType<Set<BlockPos>> type, boolean marked) {
        if (isMarked(world, pos, type) == marked) {
            return;
        }
        Chunk chunk = world.getWorldChunk(pos);
        Set<BlockPos> positions = new HashSet<>(chunk.getAttachedOrElse(type, Set.of()));
        if (marked) {
            positions.add(pos.toImmutable());
        } else {
            positions.remove(pos);
        }
        chunk.setAttached(type, positions.isEmpty() ? null : positions);
    }
}

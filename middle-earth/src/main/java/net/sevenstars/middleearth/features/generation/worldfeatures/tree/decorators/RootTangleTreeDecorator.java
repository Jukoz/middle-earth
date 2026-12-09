package net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.fluid.Fluids;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.treedecorator.TreeDecorator;
import net.minecraft.world.gen.treedecorator.TreeDecoratorType;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.BranchBlock;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;
import net.sevenstars.middleearth.features.generation.gen.TreeGenerationME;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Matted roots at a tree's foot (Mirkwood): the thin branch tips of roots that reach the ground turn into the
 * root tangle block and spread a few blocks of it over the ground around them; a ring of tangle hugs the
 * trunk foot; hanging roots dangle under arched roots and low limbs. The first log the tree placed is its foot.
 */
public class RootTangleTreeDecorator extends TreeDecorator {
    public static final MapCodec<RootTangleTreeDecorator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BlockState.CODEC.fieldOf("tangle").forGetter(d -> d.tangle),
            BlockState.CODEC.fieldOf("hanging").forGetter(d -> d.hanging),
            Codec.floatRange(0f, 1f).fieldOf("foot_ring").forGetter(d -> d.footRing),
            Codec.floatRange(0f, 1f).fieldOf("hanging_chance").forGetter(d -> d.hangingChance)
    ).apply(instance, RootTangleTreeDecorator::new));

    // hanging roots only under wood this close above the foot
    private static final int HANG_HEIGHT = 6;

    private final BlockState tangle;
    private final BlockState hanging;
    private final float footRing;
    private final float hangingChance;

    public RootTangleTreeDecorator(BlockState tangle, BlockState hanging, float footRing, float hangingChance) {
        this.tangle = tangle;
        this.hanging = hanging;
        this.footRing = footRing;
        this.hangingChance = hangingChance;
    }

    @Override
    protected TreeDecoratorType<?> getType() {
        return TreeGenerationME.ROOT_TANGLE_DECORATOR;
    }

    @Override
    public void generate(Generator generator) {
        ObjectArrayList<BlockPos> logs = generator.getLogPositions();
        if (logs.isEmpty()) return;
        Random random = generator.getRandom();
        Set<BlockPos> wood = new HashSet<>(logs);
        BlockPos foot = logs.getFirst();

        for (BlockPos pos : List.copyOf(logs)) {
            boolean thin = generator.getWorld().testBlockState(pos, s -> s.getBlock() instanceof BranchBlock);
            // root tips: a thin piece resting on the ground near the foot becomes tangle and spreads a little
            if (thin && pos.getY() <= foot.getY() + 1 && onGround(generator, pos, wood)) {
                generator.replace(pos, withWater(generator, pos, tangle));
                int spread = 1 + random.nextInt(3);
                for (int i = 0; i < spread; i++) {
                    BlockPos next = pos.offset(Direction.Type.HORIZONTAL.random(random));
                    if (generator.isAir(next) && onGround(generator, next, wood)) generator.replace(next, withWater(generator, next, tangle));
                }
            }
            // hanging roots under arched roots and low limbs
            BlockPos below = pos.down();
            if (pos.getY() <= foot.getY() + HANG_HEIGHT && pos.getY() > foot.getY() && !wood.contains(below)
                    && generator.isAir(below) && generator.isAir(below.down()) && random.nextFloat() < hangingChance) {
                generator.replace(below, withWater(generator, below, hanging));
            }
        }

        // a ring of tangle hugging the trunk foot, between the roots
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                BlockPos pos = foot.add(dx, 0, dz);
                if (wood.contains(pos) || !generator.isAir(pos) && !isWater(generator, pos)) continue;
                if (!touchesWood(pos, wood) || !onGround(generator, pos, wood) || random.nextFloat() >= footRing) continue;
                generator.replace(pos, withWater(generator, pos, tangle));
            }
        }
    }

    private static boolean touchesWood(BlockPos pos, Set<BlockPos> wood) {
        for (Direction side : Direction.Type.HORIZONTAL) if (wood.contains(pos.offset(side))) return true;
        return false;
    }

    private static boolean onGround(Generator generator, BlockPos pos, Set<BlockPos> wood) {
        BlockPos below = pos.down();
        return !wood.contains(below) && generator.getWorld().testBlockState(below,
                s -> s.blocksMovement() && !(s.getBlock() instanceof LeavesBlock) && !TreeParts.isTreeWood(s));
    }

    private static boolean isWater(Generator generator, BlockPos pos) {
        return generator.getWorld().testFluidState(pos, f -> f.isEqualAndStill(Fluids.WATER));
    }

    private static BlockState withWater(Generator generator, BlockPos pos, BlockState state) {
        return state.contains(Properties.WATERLOGGED) ? state.with(Properties.WATERLOGGED, isWater(generator, pos)) : state;
    }
}

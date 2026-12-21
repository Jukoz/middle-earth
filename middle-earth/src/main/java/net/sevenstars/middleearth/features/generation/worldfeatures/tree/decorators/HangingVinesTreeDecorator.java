package net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.BlockState;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.treedecorator.TreeDecorator;
import net.minecraft.world.gen.treedecorator.TreeDecoratorType;
import net.sevenstars.middleearth.features.generation.gen.TreeGenerationME;

/**
 * Hangs strands of a hanging plant (willow vines) under the tree's own leaves: each leaf with open air below
 * may let one down, 1-6 blocks long (now and then twice that), ending in a tip above whatever it reaches.
 */
public class HangingVinesTreeDecorator extends TreeDecorator {
    public static final MapCodec<HangingVinesTreeDecorator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BlockState.CODEC.fieldOf("vine").forGetter(d -> d.vine),
            Codec.floatRange(0f, 1f).fieldOf("probability").forGetter(d -> d.probability)
    ).apply(instance, HangingVinesTreeDecorator::new));

    private final BlockState vine;
    private final float probability;

    public HangingVinesTreeDecorator(BlockState vine, float probability) {
        this.vine = vine;
        this.probability = probability;
    }

    @Override
    protected TreeDecoratorType<?> getType() {
        return TreeGenerationME.HANGING_VINES_DECORATOR;
    }

    @Override
    public void generate(Generator generator) {
        Random random = generator.getRandom();
        for (BlockPos leaf : generator.getLeavesPositions()) {
            BlockPos below = leaf.down();
            if (!generator.isAir(below) || random.nextFloat() >= probability) continue;
            int length = 1 + random.nextInt(6);
            if (random.nextInt(6) == 0) length *= 2;
            BlockPos.Mutable pos = below.mutableCopy();
            for (int i = 0; i < length && generator.isAir(pos); i++) {
                boolean tip = i == length - 1 || !generator.isAir(pos.down());
                generator.replace(pos, vine.with(Properties.TIP, tip));
                if (tip) break;
                pos.move(Direction.DOWN);
            }
        }
    }
}

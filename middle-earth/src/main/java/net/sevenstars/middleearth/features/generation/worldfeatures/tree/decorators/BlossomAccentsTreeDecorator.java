package net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.treedecorator.TreeDecorator;
import net.minecraft.world.gen.treedecorator.TreeDecoratorType;
import net.sevenstars.middleearth.features.generation.gen.TreeGenerationME;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Some trees carry a few blossoms: single leaves, now and then a pair, swapped for the blossom block on the outside
 * of the crown where they can be seen.
 */
public class BlossomAccentsTreeDecorator extends TreeDecorator {
    public static final MapCodec<BlossomAccentsTreeDecorator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BlockState.CODEC.fieldOf("blossom").forGetter(d -> d.blossom),
            Codec.floatRange(0f, 1f).fieldOf("chance").forGetter(d -> d.chance),
            Codec.intRange(1, 64).fieldOf("min_accents").forGetter(d -> d.minAccents),
            Codec.intRange(1, 64).fieldOf("max_accents").forGetter(d -> d.maxAccents),
            Codec.floatRange(0f, 1f).fieldOf("pair_chance").forGetter(d -> d.pairChance)
    ).apply(instance, BlossomAccentsTreeDecorator::new));

    private final BlockState blossom;
    private final float chance;
    private final int minAccents;
    private final int maxAccents;
    private final float pairChance;

    public BlossomAccentsTreeDecorator(BlockState blossom, float chance, int minAccents, int maxAccents, float pairChance) {
        this.blossom = blossom;
        this.chance = chance;
        this.minAccents = minAccents;
        this.maxAccents = Math.max(minAccents, maxAccents);
        this.pairChance = pairChance;
    }

    @Override
    protected TreeDecoratorType<?> getType() {
        return TreeGenerationME.BLOSSOM_ACCENTS_DECORATOR;
    }

    @Override
    public void generate(Generator generator) {
        Random random = generator.getRandom();
        if (random.nextFloat() >= chance || generator.getLeavesPositions().isEmpty()) return;
        Set<BlockPos> leaves = new HashSet<>(generator.getLeavesPositions());
        List<BlockPos> outer = new ArrayList<>();
        for (BlockPos leaf : generator.getLeavesPositions()) {
            for (Direction direction : Direction.values()) {
                if (generator.isAir(leaf.offset(direction))) {
                    outer.add(leaf);
                    break;
                }
            }
        }
        int count = minAccents + random.nextInt(maxAccents - minAccents + 1);
        for (int n = 0; n < count && !outer.isEmpty(); n++) {
            BlockPos first = outer.remove(random.nextInt(outer.size()));
            generator.replace(first, blossom);
            if (random.nextFloat() < pairChance) {
                Direction direction = Direction.random(random);
                BlockPos second = first.offset(direction);
                if (leaves.contains(second)) {
                    generator.replace(second, blossom);
                    outer.remove(second);
                }
            }
        }
    }
}

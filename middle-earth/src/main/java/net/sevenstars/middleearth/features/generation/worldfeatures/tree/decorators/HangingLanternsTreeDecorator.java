package net.sevenstars.middleearth.features.generation.worldfeatures.tree.decorators;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.BlockState;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.treedecorator.TreeDecorator;
import net.minecraft.world.gen.treedecorator.TreeDecoratorType;
import net.sevenstars.middleearth.features.generation.gen.TreeGenerationME;

import java.util.ArrayList;
import java.util.List;

/**
 * Now and then a tree carries a few lit lanterns, each hung on a short rope from the underside of a limb
 * with open air below it, above the bare trunk and under the crown.
 */
public class HangingLanternsTreeDecorator extends TreeDecorator {
    public static final MapCodec<HangingLanternsTreeDecorator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BlockState.CODEC.fieldOf("rope").forGetter(d -> d.rope),
            BlockState.CODEC.fieldOf("lantern").forGetter(d -> d.lantern),
            Codec.floatRange(0f, 1f).fieldOf("chance").forGetter(d -> d.chance),
            Codec.intRange(1, 8).fieldOf("max_lanterns").forGetter(d -> d.maxLanterns)
    ).apply(instance, HangingLanternsTreeDecorator::new));

    private static final int MIN_HEIGHT = 6; // above the foot
    private static final int CLEAR_BELOW = 6; // open blocks under a limb before it is worth a lantern

    private final BlockState rope;
    private final BlockState lantern;
    private final float chance;
    private final int maxLanterns;

    public HangingLanternsTreeDecorator(BlockState rope, BlockState lantern, float chance, int maxLanterns) {
        this.rope = rope;
        this.lantern = lantern;
        this.chance = chance;
        this.maxLanterns = maxLanterns;
    }

    @Override
    protected TreeDecoratorType<?> getType() {
        return TreeGenerationME.HANGING_LANTERNS_DECORATOR;
    }

    @Override
    public void generate(Generator generator) {
        Random random = generator.getRandom();
        if (random.nextFloat() >= chance || generator.getLogPositions().isEmpty()) return;
        int footY = generator.getLogPositions().getFirst().getY();
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos log : generator.getLogPositions()) {
            if (log.getY() < footY + MIN_HEIGHT || !clearBelow(generator, log)) continue;
            spots.add(log);
        }
        int count = 1 + random.nextInt(maxLanterns);
        for (int n = 0; n < count && !spots.isEmpty(); n++) {
            BlockPos limb = spots.remove(random.nextInt(spots.size()));
            if (!clearBelow(generator, limb)) continue;
            int length = 1 + random.nextInt(4);
            BlockPos.Mutable pos = limb.mutableCopy();
            for (int i = 0; i < length; i++) generator.replace(pos.move(0, -1, 0), rope);
            generator.replace(pos.move(0, -1, 0), lantern.with(Properties.HANGING, true));
            // keep lanterns apart
            spots.removeIf(p -> p.getSquaredDistance(limb) < 9);
        }
    }

    private static boolean clearBelow(Generator generator, BlockPos limb) {
        for (int i = 1; i <= CLEAR_BELOW; i++) if (!generator.isAir(limb.down(i))) return false;
        return true;
    }
}

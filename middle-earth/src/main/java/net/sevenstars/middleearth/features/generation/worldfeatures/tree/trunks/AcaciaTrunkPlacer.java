package net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.trunk.TrunkPlacerType;
import net.sevenstars.middleearth.features.generation.gen.TreeGenerationME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * Acacia family: a leaning trunk that forks into two or three limbs spreading up and out, each ending under a
 * flat umbrella of level spokes; an older tree may carry one limb lower, so its crown stands in two tiers.
 * Young trees are a single stem with one small umbrella.
 */
public class AcaciaTrunkPlacer extends ProceduralTreePlacer {
    public static final MapCodec<AcaciaTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.intRange(0, 32).fieldOf("base_height").forGetter(p -> p.baseHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_a").forGetter(p -> p.firstRandomHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_b").forGetter(p -> p.secondRandomHeight),
                    Growth.CODEC.fieldOf("growth").forGetter(p -> p.growth),
                    Codec.floatRange(0f, 1f).fieldOf("lean").forGetter(p -> p.lean),
                    Codec.floatRange(0.2f, 0.8f).fieldOf("fork_height").forGetter(p -> p.forkHeight),
                    Codec.floatRange(0.2f, 1.2f).fieldOf("spread").forGetter(p -> p.spread),
                    Codec.floatRange(1f, 12f).fieldOf("crown_radius").forGetter(p -> p.crownRadius),
                    Codec.floatRange(0f, 1f).fieldOf("tier_chance").forGetter(p -> p.tierChance)
            ).apply(instance, AcaciaTrunkPlacer::new));

    protected final float lean;
    protected final float forkHeight;
    protected final float spread;
    protected final float crownRadius;
    protected final float tierChance;

    public AcaciaTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, float lean,
                             float forkHeight, float spread, float crownRadius, float tierChance) {
        super(baseHeight, firstRandomHeight, secondRandomHeight, growth);
        this.lean = lean;
        this.forkHeight = forkHeight;
        this.spread = spread;
        this.crownRadius = crownRadius;
        this.tierChance = tierChance;
    }

    @Override
    protected TrunkPlacerType<?> getType() {
        return TreeGenerationME.ACACIA_TRUNK_PLACER;
    }

    @Override
    protected double thinTrunkSway() {
        return 0.5;
    }

    // the trunk only narrows going up
    @Override
    protected void shapeRadii(TreeSkeleton tree, Shape shape, double maxRadius) {
        for (Node node : tree.nodes) {
            if (node.trunk && node.parent != null && node.parent.trunk) node.radius = Math.min(node.radius, node.parent.radius);
        }
    }

    @Override
    protected Shape grow(TreeSkeleton tree, Random random, int height, BlockPos start, float age) {
        double size = size(height);
        double radius = Math.min(MAX_REACH - 2, crownRadius * Math.max(0.45, size));
        // one stream per stage, so an older tree of the same seed keeps its layout, just larger
        Random trunkRandom = Random.create(random.nextLong()), limbRandom = Random.create(random.nextLong());
        Random crownRandom = Random.create(random.nextLong());
        double heading = trunkRandom.nextDouble() * Math.PI * 2;
        double leanAmount = lean * (0.5 + 0.5 * trunkRandom.nextDouble());
        float limbRoll = limbRandom.nextFloat(), tierRoll = limbRandom.nextFloat();
        long limbSeed = limbRandom.nextLong();

        Vec3d base = new Vec3d(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
        Node root = tree.add(base, null, true);
        // a young tree is a single stem; forks come with age
        int limbs = age < 0.3f || height < 6 ? 1 : limbRoll < 0.35f ? 3 : 2;
        int forkAt = limbs == 1 ? height - 1 : Math.max(2, Math.round(height * forkHeight));
        Vec3d leanDir = horizontal(heading).multiply(leanAmount);
        Node fork = walk(tree, root, leanDir, forkAt, true);

        List<Node> tops = new ArrayList<>();
        double crownY = base.y + height;
        for (int i = 0; i < limbs; i++) {
            Random limb = Random.create(limbSeed + (i + 1) * 0x9E3779B97F4A7C15L);
            if (limbs == 1) {
                tops.add(fork);
                break;
            }
            // limbs fan out around the lean, the first carrying on its way
            double angle = heading + (i - (limbs - 1) / 2.0) * (Math.PI * 2 / 3) + (limb.nextDouble() - 0.5) * 0.5;
            Vec3d out = horizontal(angle).multiply(spread * (0.8 + 0.4 * limb.nextDouble()));
            boolean lowTier = i == limbs - 1 && limbs > 1 && tierRoll < tierChance * age;
            double topY = crownY - (lowTier ? 2.5 + limb.nextDouble() * 1.5 : limb.nextDouble() * 1.2);
            int steps = Math.max(2, (int) Math.round((topY - fork.pos.y) / 0.8));
            tops.add(walk(tree, fork, out, steps, false));
        }

        // each limb top opens into level spokes: the umbrella's frame
        double leafLine = crownY;
        for (Node top : tops) {
            double r = radius * (top.pos.y < crownY - 2 ? 0.6 : 1.0) * (tops.size() == 1 ? 0.7 : 0.85);
            int spokes = 5 + crownRandom.nextInt(3);
            double turn = crownRandom.nextDouble() * Math.PI * 2;
            for (int s = 0; s < spokes; s++) {
                double angle = turn + s * Math.PI * 2 / spokes + (crownRandom.nextDouble() - 0.5) * 0.6;
                int length = Math.max(1, (int) Math.round(r * (0.6 + 0.4 * crownRandom.nextDouble())));
                Node node = top;
                for (int k = 0; k < length; k++) {
                    Vec3d step = horizontal(angle + (crownRandom.nextDouble() - 0.5) * 0.4).add(0, k == 0 ? 0.35 : 0.05, 0).normalize();
                    node = tree.grow(node, step, false);
                }
            }
            leafLine = Math.min(leafLine, top.pos.y - 0.5);
        }
        return new Shape(base, leafLine, crownY + 1);
    }

    // A walk that keeps its heading, with a slight bend so limbs aren't ruler-straight
    private static Node walk(TreeSkeleton tree, Node from, Vec3d out, int steps, boolean trunk) {
        Node node = from;
        for (int i = 1; i <= steps; i++) {
            double bend = trunk ? 0.6 : MathHelper.clamp(1.2 - i * 0.12, 0.5, 1.2);
            Vec3d dir = new Vec3d(out.x * bend, 1, out.z * bend).normalize();
            node = tree.grow(node, dir, trunk);
        }
        return node;
    }

    private static Vec3d horizontal(double angle) {
        return new Vec3d(Math.cos(angle), 0, Math.sin(angle));
    }
}

package net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.trunk.TrunkPlacerType;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton.Node;
import net.sevenstars.middleearth.features.generation.gen.TreeGenerationME;

/**
 * Slender family (birch, aspen). A straight thin leader to the top with a gentle sine sway. Above
 * crown_start, short branches leave the trunk on a golden-angle spiral, start steep (branch_angle from
 * vertical) and bend outward as they grow; they get shorter toward the top, so the crown is a narrow oval.
 * A branch may fork once halfway.
 */
public class SlenderTrunkPlacer extends ProceduralTreePlacer {
    private static final double GOLDEN_ANGLE = 2.39996;

    public static final MapCodec<SlenderTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.intRange(0, 32).fieldOf("base_height").forGetter(p -> p.baseHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_a").forGetter(p -> p.firstRandomHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_b").forGetter(p -> p.secondRandomHeight),
                    Growth.CODEC.fieldOf("growth").forGetter(p -> p.growth),
                    Codec.floatRange(0.1f, 0.9f).fieldOf("crown_start").forGetter(p -> p.crownStart),
                    Codec.floatRange(1f, 8f).fieldOf("branch_length").forGetter(p -> p.branchLength),
                    Codec.floatRange(10f, 85f).fieldOf("branch_angle").forGetter(p -> p.branchAngle),
                    Codec.floatRange(0.1f, 1f).fieldOf("branch_density").forGetter(p -> p.branchDensity),
                    Codec.floatRange(0f, 2f).fieldOf("sway").forGetter(p -> p.sway),
                    Codec.floatRange(0f, 1f).fieldOf("fork_chance").forGetter(p -> p.forkChance)
            ).apply(instance, SlenderTrunkPlacer::new));

    protected final float crownStart;
    protected final float branchLength;
    protected final float branchAngle;
    protected final float branchDensity;
    protected final float sway;
    protected final float forkChance;

    public SlenderTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, float crownStart,
                              float branchLength, float branchAngle, float branchDensity, float sway, float forkChance) {
        super(baseHeight, firstRandomHeight, secondRandomHeight, growth);
        this.crownStart = crownStart;
        this.branchLength = branchLength;
        this.branchAngle = branchAngle;
        this.branchDensity = branchDensity;
        this.sway = sway;
        this.forkChance = forkChance;
    }

    @Override
    protected TrunkPlacerType<?> getType() {
        return TreeGenerationME.SLENDER_TRUNK_PLACER;
    }

    @Override
    protected Shape grow(TreeSkeleton tree, Random random, int height, BlockPos start, float age) {
        Vec3d base = new Vec3d(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
        double phaseX = random.nextDouble() * Math.PI * 2, phaseZ = random.nextDouble() * Math.PI * 2;
        double period = height * (0.7 + random.nextDouble() * 0.4);
        Vec3d lean = new Vec3d(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5).multiply(0.12);

        // the sway grows with height, so the foot stays put
        Node[] trunk = new Node[height + 1];
        trunk[0] = tree.add(base, null, true);
        for (int i = 1; i <= height; i++) {
            double f = (double) i / height;
            Vec3d offset = new Vec3d(Math.sin(Math.PI * 2 * i / period + phaseX), 0, Math.sin(Math.PI * 2 * i / period + phaseZ))
                    .multiply(sway * f).add(lean.multiply(i));
            trunk[i] = tree.add(base.add(offset).add(0, i, 0), trunk[i - 1], true);
        }

        double crownBottom = base.y + height * crownStart;
        double length = branchLength * size(height);
        // each trunk node draws from its own stream, so a taller (older) replan keeps every branch it already had
        double startAngle = random.nextDouble() * Math.PI * 2;
        long branchSeed = random.nextLong();
        for (int i = 1; i < height - 1; i++) {
            Node node = trunk[i];
            Random nodeRandom = Random.create(branchSeed + i * 0x9E3779B97F4A7C15L);
            if (node.pos.y < crownBottom || nodeRandom.nextFloat() >= branchDensity) continue;
            double angle = startAngle + i * GOLDEN_ANGLE + (nodeRandom.nextDouble() - 0.5) * 0.8;
            double t = (node.pos.y - crownBottom) / Math.max(1, base.y + height - crownBottom);
            double branch = Math.max(1, length * (1 - 0.5 * t) * (0.7 + 0.6 * nodeRandom.nextDouble()));
            branch(tree, nodeRandom, node, angle, Math.toRadians(branchAngle), branch, true);
        }
        return new Shape(base, crownBottom - 0.5, MathHelper.lerp(0.5, crownBottom, base.y + height));
    }

    // Starts at "tilt" from vertical and bends outward each block; may fork once halfway
    private void branch(TreeSkeleton tree, Random random, Node from, double angle, double tilt, double length, boolean mayFork) {
        Vec3d dir = new Vec3d(Math.cos(angle) * Math.sin(tilt), Math.cos(tilt), Math.sin(angle) * Math.sin(tilt));
        int steps = (int) Math.ceil(length);
        Node node = from;
        for (int s = 1; s <= steps; s++) {
            node = tree.grow(node, dir, false);
            dir = new Vec3d(dir.x, dir.y * 0.75, dir.z).normalize();
            if (mayFork && s == steps / 2 && steps >= 3 && random.nextFloat() < forkChance) {
                double side = random.nextBoolean() ? 0.7 : -0.7;
                branch(tree, random, node, angle + side, tilt + 0.2, (steps - s) * 0.7, false);
            }
        }
    }
}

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
 * Mallorn: a straight, bare silver trunk to crown_start, then tiers of near-level spokes every tier_spacing
 * blocks, each tier turned a golden angle from the last. Spokes shorten toward the top and fork into two short
 * shoots at the tip, so the crown is a tall layered cone that never spreads past 13 blocks across.
 */
public class MallornTrunkPlacer extends ProceduralTreePlacer {
    private static final double GOLDEN_ANGLE = 2.39996;
    // spoke plus tip fork stays within 6 blocks of the trunk
    private static final double MAX_SPOKE = 4.8;

    public static final MapCodec<MallornTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.intRange(0, 40).fieldOf("base_height").forGetter(p -> p.baseHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_a").forGetter(p -> p.firstRandomHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_b").forGetter(p -> p.secondRandomHeight),
                    Growth.CODEC.fieldOf("growth").forGetter(p -> p.growth),
                    Codec.floatRange(0.2f, 0.85f).fieldOf("crown_start").forGetter(p -> p.crownStart),
                    Codec.floatRange(1.5f, 8f).fieldOf("tier_spacing").forGetter(p -> p.tierSpacing),
                    Codec.intRange(2, 8).fieldOf("spokes").forGetter(p -> p.spokes),
                    Codec.floatRange(1f, 8f).fieldOf("spoke_length").forGetter(p -> p.spokeLength),
                    Codec.floatRange(-0.3f, 0.8f).fieldOf("spoke_rise").forGetter(p -> p.spokeRise),
                    // structure mode (talan): no limbs between these heights above the foot, and a dead straight plus-shaped trunk through them
                    Codec.intRange(0, 60).optionalFieldOf("clear_from", 0).forGetter(p -> p.clearFrom),
                    Codec.intRange(0, 60).optionalFieldOf("clear_to", 0).forGetter(p -> p.clearTo)
            ).apply(instance, MallornTrunkPlacer::new));

    protected final float crownStart;
    protected final float tierSpacing;
    protected final int spokes;
    protected final float spokeLength;
    protected final float spokeRise;
    protected final int clearFrom;
    protected final int clearTo;

    public MallornTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, float crownStart,
                              float tierSpacing, int spokes, float spokeLength, float spokeRise) {
        this(baseHeight, firstRandomHeight, secondRandomHeight, growth, crownStart, tierSpacing, spokes, spokeLength, spokeRise, 0, 0);
    }

    public MallornTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, float crownStart,
                              float tierSpacing, int spokes, float spokeLength, float spokeRise, int clearFrom, int clearTo) {
        super(baseHeight, firstRandomHeight, secondRandomHeight, growth);
        this.crownStart = crownStart;
        this.tierSpacing = tierSpacing;
        this.spokes = spokes;
        this.spokeLength = spokeLength;
        this.spokeRise = spokeRise;
        this.clearFrom = clearFrom;
        this.clearTo = clearTo;
    }

    @Override
    protected TrunkPlacerType<?> getType() {
        return TreeGenerationME.MALLORN_TRUNK_PLACER;
    }

    private boolean structureMode() {
        return clearTo > clearFrom;
    }

    @Override
    public boolean placedByStructure() {
        return structureMode();
    }

    @Override
    protected double[] clearBand() {
        return structureMode() ? new double[]{clearFrom, clearTo} : null;
    }

    @Override
    protected double limbRatio() {
        return 0.45;
    }

    @Override
    protected Shape grow(TreeSkeleton tree, Random random, int height, BlockPos start, float age) {
        Vec3d base = new Vec3d(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
        double leanAngle = random.nextDouble() * Math.PI * 2;
        double leanAmount = random.nextDouble();
        Vec3d lean = structureMode() ? Vec3d.ZERO : new Vec3d(Math.cos(leanAngle), 0, Math.sin(leanAngle)).multiply(0.03 * leanAmount);
        Node[] trunk = new Node[height + 1];
        trunk[0] = tree.add(base, null, true);
        for (int i = 1; i <= height; i++) trunk[i] = tree.add(base.add(lean.multiply(i)).add(0, i, 0), trunk[i - 1], true);

        int crownBottom = Math.max(1, (int) Math.round(height * crownStart));
        if (structureMode()) crownBottom = Math.max(crownBottom, clearTo + 2);
        int lastTier = height - 2;
        double length = spokeLength * size(height);
        double startAngle = random.nextDouble() * Math.PI * 2;
        long tierSeed = random.nextLong();
        double y = crownBottom;
        for (int w = 0; y <= lastTier; w++) {
            Random tier = Random.create(tierSeed + w * 0x9E3779B97F4A7C15L);
            int i = (int) Math.round(y);
            double t = (i - crownBottom) / (double) Math.max(1, lastTier - crownBottom);
            int count = spokes + (tier.nextFloat() < 0.3f ? (tier.nextBoolean() ? 1 : -1) : 0);
            double tierAngle = startAngle + w * GOLDEN_ANGLE;
            for (int k = 0; k < count; k++) {
                double angle = tierAngle + Math.PI * 2 * k / count + (tier.nextDouble() - 0.5) * 0.5;
                double reach = MathHelper.clamp(length * (1 - 0.55 * t) * (0.85 + 0.3 * tier.nextDouble()), 1.5, MAX_SPOKE);
                spoke(tree, tier, trunk[i], angle, reach);
            }
            y += tierSpacing * (0.85 + 0.3 * tier.nextDouble());
        }
        // a small upright tuft closes the top
        for (int k = 0; k < 3; k++) {
            double angle = startAngle + k * Math.PI * 2 / 3;
            Node node = trunk[Math.max(1, height - 1)];
            Vec3d dir = new Vec3d(Math.cos(angle) * 0.6, 1, Math.sin(angle) * 0.6).normalize();
            for (int s = 0; s < 2; s++) node = tree.grow(node, dir, false);
        }
        return new Shape(base, base.y + crownBottom - 0.5, base.y + MathHelper.lerp(0.5, crownBottom, height));
    }

    // Near level out from the trunk, then two short upturned shoots at the tip
    private void spoke(TreeSkeleton tree, Random random, Node from, double angle, double reach) {
        Vec3d dir = new Vec3d(Math.cos(angle), spokeRise, Math.sin(angle)).normalize();
        int steps = (int) Math.ceil(reach);
        Node node = from;
        for (int s = 1; s <= steps; s++) node = tree.grow(node, dir, false);
        if (steps < 3) return;
        for (int side = -1; side <= 1; side += 2) {
            double a = angle + side * (0.5 + random.nextDouble() * 0.3);
            Vec3d shoot = new Vec3d(Math.cos(a), 0.4, Math.sin(a)).normalize();
            tree.grow(tree.grow(node, shoot, false), shoot, false);
        }
    }
}

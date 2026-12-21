package net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.foliage.FoliagePlacer;
import net.minecraft.world.gen.trunk.TrunkPlacerType;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton.Node;
import net.sevenstars.middleearth.features.generation.gen.TreeGenerationME;

import java.util.ArrayList;
import java.util.List;

/**
 * Conifer family (spruce, white spruce, fir, larch). One straight leader to the top with whorls of branches
 * every whorl_spacing blocks. Branch length falls off linearly toward the top, so the crown is a cone; branches
 * leave at branch_rise (negative hangs, positive lifts) and bend down by droop each block. Above the last whorl
 * the bare leader carries a narrow leafy tip spike. Older trees shed their lowest whorls (crown_start rises with
 * age), leaving a bare stubbed trunk. Every branch node carries a small flat pad, so whorls read as shelves.
 */
public class ConiferTrunkPlacer extends ProceduralTreePlacer {
    public static final MapCodec<ConiferTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.intRange(0, 32).fieldOf("base_height").forGetter(p -> p.baseHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_a").forGetter(p -> p.firstRandomHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_b").forGetter(p -> p.secondRandomHeight),
                    Growth.CODEC.fieldOf("growth").forGetter(p -> p.growth),
                    Codec.floatRange(0f, 0.9f).fieldOf("crown_start").forGetter(p -> p.crownStart),
                    Codec.floatRange(1f, 4f).fieldOf("whorl_spacing").forGetter(p -> p.whorlSpacing),
                    Codec.intRange(2, 8).fieldOf("whorl_branches").forGetter(p -> p.whorlBranches),
                    Codec.floatRange(1f, 9f).fieldOf("branch_length").forGetter(p -> p.branchLength),
                    Codec.floatRange(-1f, 1.5f).fieldOf("branch_rise").forGetter(p -> p.branchRise),
                    Codec.floatRange(0f, 0.6f).fieldOf("droop").forGetter(p -> p.droop),
                    Codec.intRange(0, 5).fieldOf("tip").forGetter(p -> p.tip),
                    Codec.floatRange(0f, 4f).fieldOf("lean").forGetter(p -> p.lean)
            ).apply(instance, ConiferTrunkPlacer::new));

    protected final float crownStart;
    protected final float whorlSpacing;
    protected final int whorlBranches;
    protected final float branchLength;
    protected final float branchRise;
    protected final float droop;
    protected final int tip;
    protected final float lean;

    public ConiferTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, float crownStart, float whorlSpacing,
                              int whorlBranches, float branchLength, float branchRise, float droop, int tip, float lean) {
        super(baseHeight, firstRandomHeight, secondRandomHeight, growth);
        this.crownStart = crownStart;
        this.whorlSpacing = whorlSpacing;
        this.whorlBranches = whorlBranches;
        this.branchLength = branchLength;
        this.branchRise = branchRise;
        this.droop = droop;
        this.tip = tip;
        this.lean = lean;
    }

    // pine and conifer limbs stay well under the trunk's thickness, so whorls don't bulk the trunk out
    @Override
    protected double limbRatio() {
        return 0.35;
    }

    @Override
    protected TrunkPlacerType<?> getType() {
        return TreeGenerationME.CONIFER_TRUNK_PLACER;
    }

    @Override
    protected Shape grow(TreeSkeleton tree, Random random, int height, BlockPos start, float age) {
        long whorlSeed = random.nextLong();
        double leanAngle = random.nextDouble() * Math.PI * 2;
        double leanAmount = lean * random.nextDouble();
        Vec3d base = new Vec3d(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);

        // the lean grows with the square of height, so the foot is upright and the top drifts
        Node[] trunk = new Node[height + 1];
        trunk[0] = tree.add(base, null, true);
        for (int i = 1; i <= height; i++) {
            double f = (double) i / height;
            Vec3d offset = new Vec3d(Math.cos(leanAngle), 0, Math.sin(leanAngle)).multiply(leanAmount * f * f);
            trunk[i] = tree.add(base.add(offset).add(0, i, 0), trunk[i - 1], true);
        }

        int crownBottom = Math.max(1, Math.round(height * MathHelper.clamp(crownStart + 0.2f * age, 0.05f, 0.85f)));
        int lastWhorl = Math.max(crownBottom, height - tip - 1);
        double length = branchLength * size(height);
        double y = crownBottom;
        for (int w = 0; y <= lastWhorl; w++) {
            int i = (int) Math.round(y);
            Random whorl = Random.create(whorlSeed + w * 0x9E3779B97F4A7C15L);
            double t = (i - crownBottom) / (double) Math.max(1, lastWhorl - crownBottom + 1);
            double reach = Math.max(1, length * (1 - t) * (0.8 + 0.4 * whorl.nextDouble()));
            int count = whorlBranches + (whorl.nextFloat() < 0.3f ? (whorl.nextBoolean() ? 1 : -1) : 0);
            double startAngle = whorl.nextDouble() * Math.PI * 2;
            for (int k = 0; k < count; k++) {
                double angle = startAngle + Math.PI * 2 * k / count + (whorl.nextDouble() - 0.5) * 0.5;
                branch(tree, whorl, trunk[i], angle, reach, true);
            }
            y += whorlSpacing * (0.8 + 0.4 * whorl.nextDouble());
        }
        return new Shape(base, trunk[crownBottom].pos.y - 0.5, MathHelper.lerp(0.4, trunk[crownBottom].pos.y, trunk[height].pos.y));
    }

    // Leaves at branch_rise and bends down by droop each block; long branches put out one side shoot halfway
    private void branch(TreeSkeleton tree, Random random, Node from, double angle, double reach, boolean mayFork) {
        Vec3d dir = new Vec3d(Math.cos(angle), branchRise, Math.sin(angle)).normalize();
        int steps = (int) Math.ceil(reach);
        // only the inner part of a limb is wood; the last block of a limb or side shoot is foliage alone (any further and its leaves would decay), so whorls don't bristle
        int wood = Math.max(steps - 1, mayFork ? (int) Math.ceil(steps * 0.55) : 0);
        Node node = from;
        for (int s = 1; s <= steps; s++) {
            node = tree.grow(node, dir, false);
            node.leafOnly = s > wood;
            // sags, then levels off rather than diving
            dir = new Vec3d(dir.x, Math.max(-0.3, dir.y - droop), dir.z).normalize();
            if (mayFork && steps >= 4 && s == steps / 2) {
                branch(tree, random, node, angle + (random.nextBoolean() ? 0.9 : -0.9), (steps - s) * 0.5, false);
            }
        }
    }

    // A pad on every branch node, and a narrow spike of small pads along the bare leader top
    @Override
    protected List<FoliagePlacer.TreeNode> leafNodes(TreeSkeleton tree, Shape shape) {
        List<FoliagePlacer.TreeNode> foliage = new ArrayList<>();
        Node top = null;
        for (Node node : tree.nodes) {
            if (node.trunk && (top == null || node.pos.y > top.pos.y)) top = node;
        }
        for (Node node : tree.nodes) {
            // branches all start inside the crown, so they keep their foliage however far they droop below its bottom
            if (node.removed || node.bare || node.trunk && node.pos.y < shape.leafLine()) continue;
            if (node.trunk) {
                if (top != null && node.pos.y > top.pos.y - tip - 1) foliage.add(new FoliagePlacer.TreeNode(BlockPos.ofFloored(node.pos), 0, false));
                continue;
            }
            foliage.add(new FoliagePlacer.TreeNode(BlockPos.ofFloored(node.pos), 0, false));
        }
        return foliage;
    }
}

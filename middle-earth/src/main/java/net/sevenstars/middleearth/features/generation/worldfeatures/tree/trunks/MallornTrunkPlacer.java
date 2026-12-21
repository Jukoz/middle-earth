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
import net.sevenstars.middleearth.features.generation.gen.TreeGenerationME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton.Node;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mallorn, in two forms.
 * Tiered (the great mallorns of Lórien): a broad silver trunk on buttress roots running straight to the top, bare to
 * crown_start, then ring above ring of long, nearly level limbs, each ring turned against the one below. Limbs keep most
 * of their reach high into the crown and only draw in near the top, so the crown is a broad dome; leaves lie in flat
 * shelves along their outer parts and the side twigs off them, and the shelves overlap into a closed golden roof.
 * Young (small mallorns): a straight leader running up through the crown, with limbs leaving it a little below the
 * leaves and rising bare into them, under a tall, gently pointed dome.
 */
public class MallornTrunkPlacer extends ProceduralTreePlacer {
    private static final double FOOT_GIRTH = 1.0; // of the family's full thickness, at the roots
    private static final double TOP_GIRTH = 0.3; // the trunk, at its top
    private static final double TIER_LIMB = 0.5; // a tier limb, against the trunk it leaves
    private static final double YOUNG_LIMB = 0.45; // a young tree's limb, against the leader
    private static final double LIMB_TAPER = 0.93; // per step along a limb
    private static final double TWIG_SHARE = 0.55; // a side twig, against the limb it grows from
    private static final double GOLDEN_TURN = 2.39996; // between tiers, so no two rings line up
    private static final int TALAN_CROWN = 26; // a talan tree rises at least this far above its talan
    private static final double SHELF_FROM = 3; // tier limbs carry leaves from this far out from the trunk's axis
    private static final double BRANCH_FROM = 0.85; // a young tree's limbs start this far up to its leaves

    public static final MapCodec<MallornTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.intRange(0, 40).fieldOf("base_height").forGetter(p -> p.baseHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_a").forGetter(p -> p.firstRandomHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_b").forGetter(p -> p.secondRandomHeight),
                    Growth.CODEC.fieldOf("growth").forGetter(p -> p.growth),
                    Codec.BOOL.fieldOf("tiered").forGetter(p -> p.tiered),
                    Codec.floatRange(0.2f, 0.85f).fieldOf("crown_start").forGetter(p -> p.crownStart),
                    // tiered: limbs per ring; young: limbs per whorl
                    Codec.intRange(2, 8).fieldOf("limbs").forGetter(p -> p.limbs),
                    // young only: how steeply the limbs rise
                    Codec.floatRange(30f, 85f).fieldOf("limb_angle").forGetter(p -> p.limbAngle),
                    // furthest any wood reaches from the trunk; leaves go about three blocks past it. Above 13 the tree
                    // must be placed at a chunk's centre, or its crown runs past what worldgen may write.
                    Codec.floatRange(2f, 24f).fieldOf("reach").forGetter(p -> p.reach),
                    // structure mode (talan): no limbs between these heights above the foot, and a dead straight plus-shaped trunk through them
                    Codec.intRange(0, 60).optionalFieldOf("clear_from", 0).forGetter(p -> p.clearFrom),
                    Codec.intRange(0, 60).optionalFieldOf("clear_to", 0).forGetter(p -> p.clearTo),
                    // tiered: each tree's crown_start moves up or down by up to this much
                    Codec.floatRange(0f, 0.3f).optionalFieldOf("crown_jitter", 0f).forGetter(p -> p.crownJitter)
            ).apply(instance, MallornTrunkPlacer::new));

    protected final boolean tiered;
    protected final float crownStart;
    protected final int limbs;
    protected final float limbAngle;
    protected final float reach;
    protected final int clearFrom;
    protected final int clearTo;
    protected final float crownJitter;

    public MallornTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, boolean tiered, float crownStart,
                              int limbs, float limbAngle, float reach) {
        this(baseHeight, firstRandomHeight, secondRandomHeight, growth, tiered, crownStart, limbs, limbAngle, reach, 0, 0, 0f);
    }

    public MallornTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, boolean tiered, float crownStart,
                              int limbs, float limbAngle, float reach, float crownJitter) {
        this(baseHeight, firstRandomHeight, secondRandomHeight, growth, tiered, crownStart, limbs, limbAngle, reach, 0, 0, crownJitter);
    }

    public MallornTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, boolean tiered, float crownStart,
                              int limbs, float limbAngle, float reach, int clearFrom, int clearTo, float crownJitter) {
        super(baseHeight, firstRandomHeight, secondRandomHeight, growth);
        this.tiered = tiered;
        this.crownStart = crownStart;
        this.limbs = limbs;
        this.limbAngle = limbAngle;
        this.reach = reach;
        this.clearFrom = clearFrom;
        this.clearTo = clearTo;
        this.crownJitter = crownJitter;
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

    // The talan's rope ladder hangs at (-2, +4) from the trunk (structure/talan.nbt), turned whichever way the talan
    // faces; its four roots run down the gaps between those four spots so the ladder always reaches the ground
    private static final double LADDER_ANGLE = Math.atan2(4, -2);
    private static final double[] TALAN_ROOTS = {
            LADDER_ANGLE + Math.PI / 4, LADDER_ANGLE + Math.PI * 3 / 4, LADDER_ANGLE + Math.PI * 5 / 4, LADDER_ANGLE + Math.PI * 7 / 4};

    @Override
    protected double[] rootAngles() {
        return structureMode() ? TALAN_ROOTS : null;
    }

    @Override
    protected double limbRatio() {
        return 0.55;
    }

    @Override
    protected double buttress() {
        return 1;
    }

    @Override
    protected Shape grow(TreeSkeleton tree, Random random, int height, BlockPos start, float age) {
        Vec3d base = new Vec3d(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
        return tiered ? growTiered(tree, random, height, base) : growYoung(tree, random, height, base);
    }

    private static Node[] leader(TreeSkeleton tree, Vec3d base, int height) {
        Node[] trunk = new Node[height + 1];
        trunk[0] = tree.add(base, null, true);
        for (int i = 1; i <= height; i++) trunk[i] = tree.add(base.add(0, i, 0), trunk[i - 1], true);
        return trunk;
    }

    // Reach of a tier at t (0 at crown_start, 1 at the top): widest a fifth of the way up, holding most of it into a
    // dome and closing over at the top
    private static double dome(double t) {
        if (t < 0.2) return 0.85 + 0.75 * t;
        double u = (t - 0.2) / 0.8;
        return Math.max(0.22, Math.sqrt(1 - u * u));
    }

    // The trunk runs to the top; a ring of limbs every three or four blocks from crown_start up
    private Shape growTiered(TreeSkeleton tree, Random random, int height, Vec3d base) {
        if (structureMode()) height = Math.max(height, clearTo + TALAN_CROWN);
        float start = crownStart + crownJitter * (random.nextFloat() * 2 - 1);
        int crownBase = (int) Math.round(height * start);
        if (structureMode()) crownBase = Math.max(crownBase, clearTo + 2);
        crownBase = Math.min(crownBase, height - 6);
        Node[] trunk = leader(tree, base, height);

        double maxReach = Math.min(reach, Math.max(3, height * 0.32));
        double turn = random.nextDouble() * Math.PI * 2;
        int top = height - 3;
        for (int y = crownBase; y <= top; y += 3 + random.nextInt(2)) {
            double t = (y - crownBase) / (double) Math.max(1, top - crownBase);
            double profile = dome(t);
            int count = Math.max(3, limbs + random.nextInt(3) - 1 - (profile < 0.45 ? 1 : 0));
            for (int k = 0; k < count; k++) {
                Random limb = Random.create(random.nextLong());
                double angle = turn + Math.PI * 2 * k / count + (limb.nextDouble() - 0.5) * 0.5;
                double length = Math.max(2, maxReach * profile * (0.85 + 0.3 * limb.nextDouble()));
                tierLimb(tree, limb, base, trunk[y], angle, length, maxReach);
            }
            turn += GOLDEN_TURN;
        }
        double leafLine = base.y + crownBase - 1;
        return new Shape(base, leafLine, leafLine - 2);
    }

    // Leaves the trunk rising, levels off through its middle and tips up at the end, with side twigs off its outer
    // two-thirds to widen the shelf of leaves it carries
    private void tierLimb(TreeSkeleton tree, Random random, Vec3d base, Node from, double angle, double length, double maxReach) {
        int steps = (int) Math.ceil(length);
        Node node = from;
        double a = angle;
        for (int s = 0; s < steps; s++) {
            double f = (s + 1) / (double) steps;
            double el = f < 0.2 ? MathHelper.lerp(f / 0.2, 0.75, 0.35)
                    : f < 0.75 ? MathHelper.lerp((f - 0.2) / 0.55, 0.35, 0.08)
                    : MathHelper.lerp((f - 0.75) / 0.25, 0.08, 0.4);
            a += (random.nextDouble() - 0.5) * 0.12;
            Vec3d dir = new Vec3d(Math.cos(a), Math.tan(el), Math.sin(a));
            if (horizontalDistance(node.pos.add(dir), base) > maxReach) break;
            node = tree.grow(node, dir, false);
            if (f > 0.33 && s % 2 == 1 && s < steps - 1) {
                for (int side = -1; side <= 1; side += 2) {
                    if (random.nextFloat() < 0.7f) twig(tree, random, base, node, a + side * (1.0 + random.nextDouble() * 0.5), 1 + random.nextInt(3), maxReach + 1.5);
                }
            }
        }
    }

    private void twig(TreeSkeleton tree, Random random, Vec3d base, Node from, double angle, int steps, double maxReach) {
        Vec3d dir = new Vec3d(Math.cos(angle), 0.1 + random.nextDouble() * 0.15, Math.sin(angle));
        Node node = from;
        for (int s = 0; s < steps; s++) {
            if (horizontalDistance(node.pos.add(dir), base) > maxReach) return;
            node = tree.grow(node, dir, false);
        }
    }

    // Crown radius of a young tree at t (0 at the leaf line, 1 at the top): a tall dome, fullest low and drawing to a
    // soft point
    private static double spire(double t) {
        if (t < 0.3) return 0.75 + 0.25 * t / 0.3;
        return Math.max(0.15, 1 - Math.pow((t - 0.3) / 0.7, 1.6));
    }

    private double youngReach(int height) {
        return MathHelper.clamp(height * 0.22, 2, reach);
    }

    // A straight leader to the top; whorls of limbs from BRANCH_FROM of the way to the leaf line up, each rising bare
    // into the crown and running out to the crown's edge at its height
    private Shape growYoung(TreeSkeleton tree, Random random, int height, Vec3d base) {
        int leaves = MathHelper.clamp((int) Math.round(height * crownStart), 2, height - 4);
        Node[] trunk = leader(tree, base, height);
        double crown = youngReach(height);
        double turn = random.nextDouble() * Math.PI * 2;
        int first = Math.max(1, (int) Math.round(leaves * BRANCH_FROM));
        for (int y = first; y <= height - 2; y += 2) {
            int count = Math.max(2, limbs + random.nextInt(2) - (y > height - 5 ? 1 : 0));
            for (int k = 0; k < count; k++) {
                Random limb = Random.create(random.nextLong());
                double angle = turn + Math.PI * 2 * k / count + (limb.nextDouble() - 0.5) * 0.6;
                double elevation = Math.toRadians(limbAngle + (limb.nextDouble() - 0.5) * 10);
                youngLimb(tree, limb, base, trunk[y], angle, elevation, leaves, height, crown);
            }
            turn += GOLDEN_TURN;
        }
        double leafLine = base.y + leaves;
        return new Shape(base, leafLine, leafLine - 2);
    }

    private void youngLimb(TreeSkeleton tree, Random random, Vec3d base, Node from, double angle, double elevation, int leaves,
                           int height, double crown) {
        Node node = from;
        double a = angle, el = elevation;
        for (int s = 0; s < crown * 3; s++) {
            el = Math.max(Math.toRadians(35), el - Math.toRadians(3));
            a += (random.nextDouble() - 0.5) * 0.15;
            Vec3d dir = new Vec3d(Math.cos(a) * Math.cos(el), Math.sin(el), Math.sin(a) * Math.cos(el));
            Vec3d next = node.pos.add(dir);
            double t = MathHelper.clamp((next.y - base.y - leaves) / Math.max(1, height - leaves), 0, 1);
            if (next.y > base.y + height + 1 || horizontalDistance(next, base) > crown * spire(t)) break;
            node = tree.grow(node, dir, false);
        }
        if (node == from) return;
        for (int side = -1; side <= 1; side += 2) {
            if (random.nextFloat() < 0.6f) twig(tree, random, base, node, a + side * (0.8 + random.nextDouble() * 0.5), 1, crown + 1);
        }
    }

    // The pipe model sizes the trunk by the limbs it carries, which leaves a mallorn thin; instead it stands at FOOT_GIRTH
    // on its roots and narrows steadily to its top. Through a talan's clear band it keeps only the band's core, at full
    // width right up to the band and again right above it.
    @Override
    protected void shapeRadii(TreeSkeleton tree, Shape shape, double maxRadius) {
        double foot = shape.base().y, top = foot;
        for (Node node : tree.nodes) if (node.trunk) top = Math.max(top, node.pos.y);
        double[] band = clearBand();
        for (Node node : tree.nodes) {
            if (!node.trunk) continue;
            double y = node.pos.y - foot;
            if (band != null && y >= band[0] - 1 && y <= band[1] + 1) continue;
            double target = maxRadius * MathHelper.lerp(y / Math.max(1, top - foot), FOOT_GIRTH, TOP_GIRTH);
            node.radius = Math.max(node.radius, target);
        }
        // the limbs likewise: thick where they leave the trunk, tapering step by step; a side twig is much thinner than
        // the limb it grows from (parents come before children in the list)
        Map<Node, Node> main = new HashMap<>();
        for (Node node : tree.nodes) {
            if (node.trunk || node.parent == null || node.removed || node.bare || node.parent.trunk) continue;
            Node best = main.get(node.parent);
            if (best == null || node.radius > best.radius) main.put(node.parent, node);
        }
        for (Node node : tree.nodes) {
            if (node.trunk || node.parent == null || node.bare) continue;
            Node parent = node.parent;
            double floor;
            if (parent.trunk) floor = parent.radius * (tiered ? TIER_LIMB : YOUNG_LIMB);
            else if (parent.children <= 1) floor = parent.radius * LIMB_TAPER;
            else floor = parent.radius * (main.get(parent) == node ? LIMB_TAPER : TWIG_SHARE);
            node.radius = Math.min(parent.radius, Math.max(node.radius, floor));
        }
    }

    // Tiered: shelves on every other limb node from SHELF_FROM out, full clumps on the twig and limb tips and the trunk's
    // top. Young: full clumps on the tips, smaller ones along the limbs and up the leader inside the crown, so it reads as
    // one closed dome.
    @Override
    protected List<FoliagePlacer.TreeNode> leafNodes(TreeSkeleton tree, Shape shape) {
        List<FoliagePlacer.TreeNode> foliage = new ArrayList<>();
        Vec3d base = shape.base();
        for (Node node : tree.nodes) {
            if (node.removed || node.bare || node.pos.y < shape.leafLine()) continue;
            BlockPos at = BlockPos.ofFloored(node.pos);
            if (node.children == 0) {
                foliage.add(new FoliagePlacer.TreeNode(at, 0, false));
                continue;
            }
            if (!tiered && node.trunk) {
                if (((int) (node.pos.y - base.y)) % 2 == 0) foliage.add(new FoliagePlacer.TreeNode(at, -1, false));
                continue;
            }
            if (node.trunk || node.depth % 2 != 0) continue;
            if (!tiered) foliage.add(new FoliagePlacer.TreeNode(at, -1, false));
            else if (horizontalDistance(node.pos, base) >= SHELF_FROM) foliage.add(new FoliagePlacer.TreeNode(at, 0, false));
        }
        return foliage;
    }
}

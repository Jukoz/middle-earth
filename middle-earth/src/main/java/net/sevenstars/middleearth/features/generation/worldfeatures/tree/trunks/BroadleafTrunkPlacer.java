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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Broadleaf family (oak, maple, beech, chestnut, holly, lebethron...).
 * Trunk: a random walk that keeps most of its heading (lean) with occasional kinks; it may fork low into
 * two or three leaders. Crown: space colonization. Attraction points fill a flattened dome, plus, for tall
 * broadleaves ("column" > 0), lumps up the upper trunk; every step each branch node grows one block toward
 * the average direction of the points nearest to it, and reached points are removed.
 */
public class BroadleafTrunkPlacer extends ProceduralTreePlacer {
    private static final int MAX_NODES = 1800;
    private static final int MAX_GROWTH_STEPS = 90;

    public static final MapCodec<BroadleafTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.intRange(0, 32).fieldOf("base_height").forGetter(p -> p.baseHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_a").forGetter(p -> p.firstRandomHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_b").forGetter(p -> p.secondRandomHeight),
                    Growth.CODEC.fieldOf("growth").forGetter(p -> p.growth),
                    Codec.floatRange(0.1f, 0.95f).fieldOf("trunk_ratio").forGetter(p -> p.trunkRatio),
                    Codec.floatRange(0f, 1f).fieldOf("lean").forGetter(p -> p.lean),
                    Codec.floatRange(0f, 1f).fieldOf("kink").forGetter(p -> p.kink),
                    Codec.floatRange(1f, 12f).fieldOf("crown_radius").forGetter(p -> p.crownRadius),
                    Codec.floatRange(1f, 16f).fieldOf("crown_height").forGetter(p -> p.crownHeight),
                    Codec.intRange(4, 200).fieldOf("attractors").forGetter(p -> p.attractors),
                    Codec.floatRange(0f, 1f).fieldOf("droop").forGetter(p -> p.droop),
                    Codec.floatRange(0f, 1f).fieldOf("low_branch_chance").forGetter(p -> p.lowBranchChance),
                    Codec.floatRange(0f, 1f).optionalFieldOf("split_chance", 0f).forGetter(p -> p.splitChance),
                    Codec.floatRange(0f, 1f).optionalFieldOf("column", 0f).forGetter(p -> p.column),
                    Codec.floatRange(0f, 0.9f).optionalFieldOf("low_crown", 0f).forGetter(p -> p.lowCrown)
            ).apply(instance, BroadleafTrunkPlacer::new));

    protected final float trunkRatio;
    protected final float lean;
    protected final float kink;
    protected final float crownRadius;
    protected final float crownHeight;
    protected final int attractors;
    protected final float droop;
    protected final float lowBranchChance;
    protected final float splitChance;
    protected final float column;
    // how much of the bare trunk a full-grown tree gives over to crown (0 = none); phases in from age 0.3 to 0.7
    protected final float lowCrown;

    public BroadleafTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, float trunkRatio, float lean,
                                float kink, float crownRadius, float crownHeight, int attractors, float droop, float lowBranchChance,
                                float splitChance, float column) {
        this(baseHeight, firstRandomHeight, secondRandomHeight, growth, trunkRatio, lean, kink, crownRadius, crownHeight, attractors, droop,
                lowBranchChance, splitChance, column, 0f);
    }

    public BroadleafTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, float trunkRatio, float lean,
                                float kink, float crownRadius, float crownHeight, int attractors, float droop, float lowBranchChance,
                                float splitChance, float column, float lowCrown) {
        super(baseHeight, firstRandomHeight, secondRandomHeight, growth);
        this.lowCrown = lowCrown;
        this.trunkRatio = trunkRatio;
        this.lean = lean;
        this.kink = kink;
        this.crownRadius = crownRadius;
        this.crownHeight = crownHeight;
        this.attractors = attractors;
        this.droop = droop;
        this.lowBranchChance = lowBranchChance;
        this.splitChance = splitChance;
        this.column = column;
    }

    // a young 1-wide trunk keeps only a little of its lean, so it doesn't zigzag up in whole-block jogs
    @Override
    protected double thinTrunkSway() {
        return 0.3;
    }

    @Override
    protected TrunkPlacerType<?> getType() {
        return TreeGenerationME.BROADLEAF_TRUNK_PLACER;
    }

    // the trunk only ever narrows going up, so no thick stretch sits on a thinner one (parents come before children)
    @Override
    protected void shapeRadii(TreeSkeleton tree, Shape shape, double maxRadius) {
        for (Node node : tree.nodes) {
            if (node.trunk && node.parent != null && node.parent.trunk) node.radius = Math.min(node.radius, node.parent.radius);
        }
    }

    @Override
    protected Shape grow(TreeSkeleton tree, Random random, int height, BlockPos start, float age) {
        // the crown scales with the grown height; branch spacing stays fixed, so the point count follows the crown's spread
        double size = size(height);
        float radius = (float) Math.min(MAX_REACH, crownRadius * size);
        float crownH = (float) (crownHeight * size);
        // older trees with a low crown: a shorter bare trunk, and the crown stretched down over the difference
        double mature = MathHelper.clamp((age - 0.3) / 0.4, 0, 1);
        float ratio = (float) (trunkRatio * (1 - lowCrown * mature * mature * (3 - 2 * mature)));
        crownH += (float) ((trunkRatio - ratio) * height);
        int count = (int) Math.round(attractors * Math.pow(Math.min(size, 3), 1.2) * crownH / Math.max(0.01, crownHeight * size));

        // one stream per stage, so an older tree of the same seed keeps its trunk and crown layout, just larger
        Random trunkRandom = Random.create(random.nextLong()), domeRandom = Random.create(random.nextLong());
        Random columnRandom = Random.create(random.nextLong()), lowRandom = Random.create(random.nextLong());
        random = Random.create(random.nextLong());

        Vec3d base = new Vec3d(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
        List<Node> tops = growTrunk(tree, trunkRandom, height, base, ratio);
        Vec3d top = Vec3d.ZERO;
        for (Node node : tops) top = top.add(node.pos);
        top = top.multiply(1.0 / tops.size());

        Vec3d drift = new Vec3d(top.x - base.x, 0, top.z - base.z);
        Vec3d centre = top.add(drift.multiply(0.5)).add(0, crownH * 0.45, 0);
        int columnCount = Math.round(count * column);
        List<Vec3d> points = scatterDome(domeRandom, count - columnCount, centre, radius, crownH, top);
        double leafLine = top.y - 1;
        if (columnCount > 0) {
            double low = base.y + height * 0.35;
            points.addAll(scatterColumn(columnRandom, columnCount, base, low, top.y, radius));
            leafLine = low - 1;
        }
        addLowBranch(lowRandom, points, base, height, radius, count);
        colonize(tree, points, random, radius, crownH, base.y + 3);
        return new Shape(base, leafLine - 2, centre.y);
    }

    // Leaning random walk with kinks; may fork low into two or three leaders. Returns the leader tops.
    private List<Node> growTrunk(TreeSkeleton tree, Random random, int height, Vec3d base, float ratio) {
        double angle = random.nextDouble() * Math.PI * 2;
        Vec3d leanDir = horizontal(angle).multiply(lean * (0.4 + 0.6 * random.nextDouble()));
        Node root = tree.add(base, null, true);
        int length = Math.max(2, Math.round(height * ratio));
        List<Node> tops = new ArrayList<>();
        // fractions rather than bounded ints, and a stream per leader, so a taller replan forks at the same place
        boolean split = random.nextFloat() < splitChance;
        double forkFraction = random.nextDouble();
        int leaders = random.nextFloat() < 0.25f ? 3 : 2;
        long leaderSeed = random.nextLong();
        if (split && length > 4) {
            int forkAt = 1 + (int) (forkFraction * Math.max(1, length / 3));
            Node fork = walk(tree, Random.create(leaderSeed), root, leanDir, forkAt);
            double spread = Math.PI * 2 / leaders;
            for (int i = 0; i < leaders; i++) {
                Random leaderRandom = Random.create(leaderSeed + (i + 1) * 0x9E3779B97F4A7C15L);
                Vec3d dir = horizontal(angle + spread * i + (leaderRandom.nextDouble() - 0.5) * 0.6).multiply(0.45 + lean * 0.4);
                tops.add(walk(tree, leaderRandom, fork, dir, length - forkAt - leaderRandom.nextInt(2)));
            }
        } else {
            tops.add(walk(tree, Random.create(leaderSeed), root, leanDir, length));
        }
        return tops;
    }

    private Node walk(TreeSkeleton tree, Random random, Node from, Vec3d leanDir, int steps) {
        Vec3d dir = new Vec3d(0, 1, 0).add(leanDir.multiply(0.6)).normalize();
        Node node = from;
        for (int i = 1; i <= steps; i++) {
            if (i > 1 && random.nextFloat() < kink * 0.45f) {
                dir = dir.add(horizontal(random.nextDouble() * Math.PI * 2).multiply(kink * 0.9));
            }
            dir = dir.multiply(0.75).add(leanDir.multiply(0.25)).add(0, 0.3, 0).normalize();
            node = tree.grow(node, dir, true);
        }
        return node;
    }

    // A flattened dome, flat on top, with the core under the crown kept open
    private static List<Vec3d> scatterDome(Random random, int count, Vec3d centre, float radius, float crownH, Vec3d top) {
        List<Vec3d> points = new ArrayList<>();
        int guard = count * 20;
        while (points.size() < count && guard-- > 0) {
            double x = random.nextDouble() * 2 - 1, y = random.nextDouble() * 2 - 1, z = random.nextDouble() * 2 - 1;
            if (x * x + y * y + z * z > 1) continue;
            if (y > 0.35) y = 0.35 + (y - 0.35) * 0.45;
            Vec3d point = centre.add(x * radius, y * crownH * 0.5, z * radius);
            if (point.y < top.y - 1) continue;
            if (horizontalDistance(point, top) < 1.2 && point.y < centre.y) continue;
            points.add(point);
        }
        return points;
    }

    // Tall broadleaves: small lumps of points around the upper trunk, so leaves sit on short side branches all the way up
    private static List<Vec3d> scatterColumn(Random random, int count, Vec3d base, double low, double high, float radius) {
        List<Vec3d> points = new ArrayList<>();
        double angle = random.nextDouble() * Math.PI * 2;
        while (points.size() < count) {
            angle += 2.4 + (random.nextDouble() - 0.5);
            double y = low + random.nextDouble() * Math.max(1, high - low);
            Vec3d lump = new Vec3d(base.x, y, base.z).add(horizontal(angle).multiply(radius * (0.45 + random.nextDouble() * 0.35)));
            for (int i = 0; i < 5 && points.size() < count; i++) {
                points.add(lump.add(random.nextDouble() * 3 - 1.5, random.nextDouble() * 1.5 - 0.5, random.nextDouble() * 3 - 1.5));
            }
        }
        return points;
    }

    private void addLowBranch(Random random, List<Vec3d> points, Vec3d base, int height, float radius, int count) {
        // only trees tall enough to carry a limb below the crown; it stays 4+ blocks up and inside the crown's spread
        if (random.nextFloat() >= lowBranchChance || height < 10) return;
        double reach = radius * (0.65 + random.nextDouble() * 0.25);
        Vec3d anchor = base.add(horizontal(random.nextDouble() * Math.PI * 2).multiply(reach)).add(0, Math.max(4, height * (0.4 + random.nextDouble() * 0.15)), 0);
        for (int i = 0; i < Math.max(3, count / 10); i++) {
            points.add(anchor.add(random.nextDouble() * 3 - 1.5, random.nextDouble() * 1.5 - 0.5, random.nextDouble() * 3 - 1.5));
        }
    }

    private void colonize(TreeSkeleton tree, List<Vec3d> points, Random random, float radius, float crownH, double floor) {
        List<Node> nodes = tree.nodes;
        double influence = Math.max(radius, crownH) * 1.25 + 2;
        double influenceSq = influence * influence;
        double killSq = 2.3 * 2.3;
        // at most two shoots from any point (a trunk node already has its own continuation), so limbs don't tangle
        Map<Node, Integer> shoots = new HashMap<>();
        for (Node node : nodes) if (node.parent != null) shoots.merge(node.parent, 1, Integer::sum);
        // nodes are only ever added, so each point's nearest node is kept and checked against the new ones alone
        int count = points.size();
        Vec3d[] pts = points.toArray(new Vec3d[0]);
        int[] nearest = new int[count];
        double[] best = new double[count];
        java.util.Arrays.fill(nearest, -1);
        java.util.Arrays.fill(best, influenceSq);
        int measured = 0;
        for (int step = 0; step < MAX_GROWTH_STEPS && count > 0 && nodes.size() < MAX_NODES; step++) {
            for (int p = 0; p < count; p++) {
                for (int i = measured; i < nodes.size(); i++) {
                    double d = nodes.get(i).pos.squaredDistanceTo(pts[p]);
                    if (d < best[p]) {
                        best[p] = d;
                        nearest[p] = i;
                    }
                }
            }
            measured = nodes.size();
            Vec3d[] pull = new Vec3d[nodes.size()];
            for (int p = 0; p < count; p++) {
                int near = nearest[p];
                if (near < 0) continue;
                Vec3d toward = pts[p].subtract(nodes.get(near).pos).normalize();
                pull[near] = pull[near] == null ? toward : pull[near].add(toward);
            }
            int before = nodes.size();
            for (int i = 0; i < before && nodes.size() < MAX_NODES; i++) {
                if (pull[i] == null) continue;
                Node from = nodes.get(i);
                if (shoots.getOrDefault(from, 0) >= 2) continue;
                Vec3d dir = pull[i].normalize().add(0, 0.12 - droop * 0.25, 0);
                dir = dir.add((random.nextDouble() - 0.5) * 0.12, (random.nextDouble() - 0.5) * 0.08, (random.nextDouble() - 0.5) * 0.12).normalize();
                // branches may sag a little but never dive: no steeper than a gentle slope, never near the ground
                if (dir.y < -0.3) dir = new Vec3d(dir.x, -0.3, dir.z).normalize();
                Vec3d grown = from.pos.add(dir);
                if (grown.y < floor) continue;
                if (tooClose(nodes, grown, before)) continue;
                tree.add(grown, from, false);
                shoots.merge(from, 1, Integer::sum);
            }
            if (nodes.size() == before) break;
            int kept = 0;
            for (int p = 0; p < count; p++) {
                boolean reached = false;
                for (int i = before; i < nodes.size() && !reached; i++) reached = nodes.get(i).pos.squaredDistanceTo(pts[p]) < killSq;
                if (reached) continue;
                pts[kept] = pts[p];
                nearest[kept] = nearest[p];
                best[kept] = best[p];
                kept++;
            }
            count = kept;
        }
        points.clear();
        for (int p = 0; p < count; p++) points.add(pts[p]);
    }

    // A node growing into the same spot as one made this step would close a loop
    private static boolean tooClose(List<Node> nodes, Vec3d pos, int firstNew) {
        for (int i = firstNew; i < nodes.size(); i++) {
            if (nodes.get(i).pos.squaredDistanceTo(pos) < 0.36) return true;
        }
        return false;
    }

    private static Vec3d horizontal(double angle) {
        return new Vec3d(Math.cos(angle), 0, Math.sin(angle));
    }
}

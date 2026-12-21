package net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks;

import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.TestableWorld;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.foliage.FoliagePlacer;
import net.minecraft.world.gen.trunk.TrunkPlacer;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeAltitude;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton.Node;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeVoxelizer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Shared engine for the procedural tree families. A family only grows the skeleton; this class then picks
 * the tree's age, adds dead stubs on the bare trunk and bare twigs under the crown, breaks branches off old
 * trees, sets thickness by the pipe model, turns it into blocks and hands the leaf points to the foliage placer.
 * Everything uses the feature's seeded random, so a seed always gives the same tree.
 */
public abstract class ProceduralTreePlacer extends TrunkPlacer {
    private static final int SNAG_SMOOTHING = 4; // passes, against limbs winding back and forth
    private static final double JUVENILE_RADIUS = 0.5;
    private static final double SNAG_LIMB = 0.45; // the thinnest wood a dead tree keeps (drawn as logs)
    private static final int SNAG_STUB_ONE_IN = 3;

    private static final double PIPE_EXPONENT = 2.6;
    // worldgen may only write a little over a chunk away from the tree, so crowns stay inside this
    protected static final float MAX_REACH = 14f;
    private static final double BAND_CORE = 1.1;

    protected final Growth growth;

    protected ProceduralTreePlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth) {
        super(baseHeight, firstRandomHeight, secondRandomHeight);
        this.growth = growth;
    }

    /**
     * What a family tells the engine about the tree it grew.
     * @param base     trunk foot, centre of the block
     * @param leafLine nodes below this height carry no leaves and the trunk below it may get stubs
     * @param crownMid twigs only sprout from branch nodes below this height
     */
    protected record Shape(Vec3d base, double leafLine, double crownMid) {
    }

    // How big this tree is against the height its shape settings were tuned at (base_height)
    protected double size(int height) {
        return height / (double) Math.max(1, baseHeight);
    }

    public Growth growth() {
        return growth;
    }

    protected abstract Shape grow(TreeSkeleton tree, Random random, int height, BlockPos start, float age);

    @Override
    public List<FoliagePlacer.TreeNode> generate(TestableWorld world, BiConsumer<BlockPos, BlockState> replacer, Random random,
                                                 int height, BlockPos startPos, TreeFeatureConfig config) {
        setToDirt(world, replacer, random, startPos.down(), config);
        float age = growth.pickAge(random);
        float jitter = random.nextFloat();
        int grownHeight = growth.heightOld() > 0
                ? Math.max(3, Math.round(growth.heightAt(age) * (0.92f + 0.16f * jitter)))
                : Math.max(4, Math.round(height * Growth.scale(age, 0.6f, 1.15f)));
        // shorter up high (see TreeAltitude)
        // (a tree a structure plants must still fit that structure)
        if (!placedByStructure()) grownHeight = Math.max(3, Math.round(grownHeight * TreeAltitude.factor(world, startPos, growth.altitude().orElse(null))));
        Integer juvenile = Growth.juvenileHeight();
        if (juvenile != null) grownHeight = Math.max(2, juvenile);

        // the skeleton and the extras draw from their own streams, so an older replan of the same seed keeps
        // the same layout instead of shifting every later draw
        Random shapeRandom = Random.create(random.nextLong());
        Random extrasRandom = Random.create(random.nextLong());
        Random snagRandom = Random.create(random.nextLong()), rootRandom = Random.create(random.nextLong());
        TreeSkeleton tree = new TreeSkeleton();
        Shape shape = grow(tree, shapeRandom, grownHeight, startPos, age);
        tree.smoothBranches(growth.snag() ? SNAG_SMOOTHING : 2);
        breakSnagTop(tree, snagRandom, shape);
        addStubs(tree, extrasRandom, age, shape);
        addTwigs(tree, extrasRandom, shape);
        breakOldBranches(tree, extrasRandom, age);
        double maxRadius = growth.maxRadius() * Growth.scale(age, 0.5f, 1.1f) * (placedByStructure() ? 1f : TreeAltitude.girth(world, startPos));
        if (growth.slenderness() > 0) maxRadius = Math.min(maxRadius, grownHeight * growth.slenderness());
        // an understory pole or whip is a single stem
        if (juvenile != null) maxRadius = Math.min(maxRadius, JUVENILE_RADIUS);
        tree.assignRadii(growth.twigRadius(), maxRadius, PIPE_EXPONENT);
        fitClearBand(tree, shape);
        capLimbs(tree);
        shapeRadii(tree, shape, maxRadius);
        if (growth.snag()) shedTwigs(tree);
        if (thinTrunkSway() < 1) tree.stiffenThinTrunk(1.0, thinTrunkSway());
        addRoots(world, tree, rootRandom, age);
        List<FoliagePlacer.TreeNode> foliage = growth.snag() ? List.of() : leafNodes(tree, shape);
        addTopSpike(tree, extrasRandom);

        BlockState log = config.trunkProvider.get(random, startPos);
        TreeVoxelizer blocks = new TreeVoxelizer(log, TreeParts.setForLog(log.getBlock())).barkEnds(!growth.snag() && !isDeadWood(log));
        for (Node node : tree.nodes) {
            if (node.parent != null && !node.removed && !node.leafOnly && !node.parent.leafOnly) blocks.segment(node.parent.pos, node.pos, node.radius);
        }
        decorate(world, random, tree, shape, blocks, age);
        double[] band = clearBand();
        if (band != null) blocks.clipToCore(startPos, (int) band[0] - 1, (int) band[1] + 1);
        blocks.place(world, replacer);
        return foliage;
    }

    // Dead, rotten and charred woods keep their cut ends showing
    private static boolean isDeadWood(BlockState log) {
        String path = Registries.BLOCK.getId(log.getBlock()).getPath();
        return path.contains("deadwood") || path.contains("rotten") || path.contains("scorched");
    }

    // True for a tree a structure places as part of itself (the talan mallorn), which the structure-spacing rule must let through
    public boolean placedByStructure() {
        return false;
    }

    // Heights above the foot, {from, to}, that a structure built around the trunk needs kept clear; null for none
    protected double[] clearBand() {
        return null;
    }

    private boolean inClearBand(Node node, Shape shape) {
        double[] band = clearBand();
        double y = node.pos.y - shape.base().y;
        return band != null && y >= band[0] - 1 && y <= band[1] + 1;
    }

    // Through a clear band the trunk is exactly BAND_CORE thick (a plus of five logs, as the talan builds around it), widens
    // again above it, and narrows to it over the few blocks below
    private void fitClearBand(TreeSkeleton tree, Shape shape) {
        double[] band = clearBand();
        if (band == null) return;
        for (Node node : tree.nodes) {
            if (!node.trunk) continue;
            double y = node.pos.y - shape.base().y;
            if (y >= band[0] - 1 && y <= band[1] + 1) node.radius = BAND_CORE;
            else if (y > band[1]) node.radius = Math.min(node.radius, BAND_CORE + (y - band[1] - 1) * 0.5);
            else node.radius = Math.min(node.radius, BAND_CORE + (band[0] - 1 - y) * 0.35);
        }
    }

    // How much of its sideways drift a 1-wide trunk keeps (1 = all)
    protected double thinTrunkSway() {
        return 1;
    }

    // How thick a limb may be where it leaves the trunk, against the trunk there (1 = no cap)
    protected double limbRatio() {
        return 1;
    }

    // Limbs never outgrow their limb ratio at the trunk, and taper outward from there; parents come before children in the list
    private void capLimbs(TreeSkeleton tree) {
        double ratio = limbRatio();
        if (ratio >= 1) return;
        for (Node node : tree.nodes) {
            if (node.trunk || node.parent == null) continue;
            node.radius = Math.min(node.radius, node.parent.trunk ? node.parent.radius * ratio : node.parent.radius);
        }
    }

    // A dead tree has lost its fine wood: only limbs thick enough to stand as logs remain, ending where they thin out or
    // in a one-block broken stub, so a snag reads as a few stark limbs rather than a tangle of branches
    private static void shedTwigs(TreeSkeleton tree) {
        Set<Node> stubs = new HashSet<>();
        for (Node node : tree.nodes) {
            if (node.trunk || node.parent == null) continue;
            // nothing grows on from a stub
            if (node.parent.removed || stubs.contains(node.parent)) {
                node.removed = true;
                continue;
            }
            if (node.radius >= SNAG_LIMB) continue;
            boolean stub = node.parent.radius >= SNAG_LIMB && !node.parent.trunk
                    && Math.floorMod(MathHelper.hashCode(BlockPos.ofFloored(node.pos)), SNAG_STUB_ONE_IN) == 0;
            if (!stub) {
                node.removed = true;
                continue;
            }
            node.radius = SNAG_LIMB;
            node.bare = true;
            stubs.add(node);
        }
    }

    // Families may reshape the finished radii here (a taper), after the pipe model and the limb caps
    protected void shapeRadii(TreeSkeleton tree, Shape shape, double maxRadius) {
    }

    // Families add extra pieces here (roots, collars) before the blocks are placed
    protected void decorate(TestableWorld world, Random random, TreeSkeleton tree, Shape shape, TreeVoxelizer blocks, float age) {
    }

    // Branch tips carry a full clump; small inner nodes a smaller one, so the crown fills in between tips
    protected List<FoliagePlacer.TreeNode> leafNodes(TreeSkeleton tree, Shape shape) {
        List<FoliagePlacer.TreeNode> foliage = new ArrayList<>();
        for (Node node : tree.nodes) {
            if (node.removed || node.bare || node.pos.y < shape.leafLine()) continue;
            if (node.children == 0) {
                foliage.add(new FoliagePlacer.TreeNode(BlockPos.ofFloored(node.pos), 0, false));
            } else if (!node.trunk && node.radius < growth.twigRadius() * 1.8 && node.depth % 2 == 0) {
                foliage.add(new FoliagePlacer.TreeNode(BlockPos.ofFloored(node.pos), -1, false));
            }
        }
        return foliage;
    }

    // A snag often stands with its top broken off somewhere between half and most of the way up
    private void breakSnagTop(TreeSkeleton tree, Random random, Shape shape) {
        float roll = random.nextFloat(), at = random.nextFloat();
        if (!growth.snag() || roll >= 0.6f) return;
        // measured against the whole tree, not just the trunk: a broadleaf trunk ends where its crown starts, and
        // breaking it there would take the whole crown off and leave a post
        double top = shape.base().y;
        for (Node node : tree.nodes) top = Math.max(top, node.pos.y);
        double cutY = shape.base().y + (top - shape.base().y) * (0.5 + 0.35 * at);
        Set<Node> cuts = new HashSet<>();
        for (Node node : tree.nodes) {
            if (node.parent != null && node.pos.y > cutY && node.parent.pos.y <= cutY) cuts.add(node);
        }
        tree.cut(cuts);
    }

    // Roots spread from the foot of a grown trunk and run down into the ground: a low flare (root_arch 0) that
    // leaves the trunk about its own width up, or tall arches (root_arch 1) that leave it higher and stay level
    // before plunging. They get their radius here, after the pipe model, so they never thicken the trunk.
    // A species with no roots of its own still shows a few short, low ones once its trunk is a real tube (middle age on).
    private void addRoots(TestableWorld world, TreeSkeleton tree, Random random, float age) {
        boolean subtle = growth.roots() == 0;
        double[] fixedAngles = rootAngles();
        int count = Growth.juvenileHeight() != null ? 0 : fixedAngles != null ? fixedAngles.length
                : subtle ? (age < 0.35f ? 0 : age < 0.75f ? 3 : 4) : Math.round(growth.roots() * Growth.scale(age, 0.2f, 1f));
        double startAngle = random.nextDouble() * Math.PI * 2;
        long seed = random.nextLong();
        Node foot = tree.nodes.get(0), stem = null;
        for (Node node : tree.nodes) {
            if (node.parent == foot && node.trunk) {
                stem = node;
                break;
            }
        }
        if (count == 0 || stem == null || stem.radius < (subtle ? 1.0 : 0.6)) return;
        double r = stem.radius, arch = growth.rootArch(), fin = buttress();
        for (int k = 0; k < count; k++) {
            Random root = Random.create(seed + (k + 1) * 0x9E3779B97F4A7C15L);
            double spread = (root.nextDouble() - 0.5) * 0.8;
            double angle = fixedAngles != null ? fixedAngles[k] : startAngle + Math.PI * 2 * k / count + spread;
            Vec3d out = new Vec3d(Math.cos(angle), 0, Math.sin(angle));
            double reach = subtle ? r + 0.8 + root.nextDouble() : r + 1.5 + root.nextDouble() * 1.5 + arch * 1.5 + fin;
            double rise = subtle ? r * 0.35 + 0.3 : r * (0.5 + 0.9 * fin) + 0.5 + arch * (1.2 + r * 0.5) * (0.8 + 0.4 * root.nextDouble());
            Node anchor = foot;
            for (Node node : tree.nodes) {
                if (node.trunk && Math.abs(node.pos.y - foot.pos.y - rise) < Math.abs(anchor.pos.y - foot.pos.y - rise)) anchor = node;
            }
            // the root runs down to whatever ground (or water bed) is under its far end, uphill or down
            Vec3d end = new Vec3d(anchor.pos.x, 0, anchor.pos.z).add(out.multiply(reach));
            double endY = groundAt(world, end.x, end.z, foot.pos.y + rise + 2, foot.pos.y - 8) + 0.3;
            double startY = Math.max(foot.pos.y + 0.3 + rise, endY + 0.5);
            int steps = (int) Math.ceil(reach) + 1;
            Node prev = anchor;
            for (int i = 1; i <= steps; i++) {
                double t = (double) i / steps;
                double h = (startY - endY) * MathHelper.lerp(arch, Math.pow(1 - t, 2 + fin), 1 - t * t * t * t);
                Vec3d pos = new Vec3d(anchor.pos.x, endY + h, anchor.pos.z).add(out.multiply(r * 0.5 + (reach - r * 0.5) * t));
                Node node = tree.add(pos, prev, false);
                node.bare = true;
                double thick = subtle ? Math.min(0.7, r * 0.35) : MathHelper.lerp(fin, Math.min(1.0, r * 0.4), r * 0.6);
                node.radius = MathHelper.lerp(t, thick, growth.twigRadius() * 1.5);
                prev = node;
            }
        }
    }

    // Exact root directions (radians, x = cos, z = sin) for a tree a structure needs kept clear on some sides; null for free roots
    protected double[] rootAngles() {
        return null;
    }

    // How much the roots stand up as fins against the trunk foot before dropping to the ground (0 = none, 1 = full buttresses)
    protected double buttress() {
        return 0;
    }

    // Height of the top of the first solid block at or below fromY (water, plants and leaves don't count), or minY
    private static double groundAt(TestableWorld world, double x, double z, double fromY, double minY) {
        BlockPos.Mutable pos = new BlockPos.Mutable(MathHelper.floor(x), MathHelper.floor(fromY), MathHelper.floor(z));
        for (; pos.getY() > minY; pos.move(Direction.DOWN)) {
            if (world.testBlockState(pos, s -> s.blocksMovement() && !(s.getBlock() instanceof LeavesBlock) && !TreeParts.isTreeWood(s))) return pos.getY() + 1;
        }
        return minY;
    }

    // Short dead stubs where lower branches broke off the bare trunk; more on older trees
    private void addStubs(TreeSkeleton tree, Random random, float age, Shape shape) {
        float chance = growth.stubChance() * 0.5f * Growth.scale(age, 0.3f, 1.3f);
        for (Node node : new ArrayList<>(tree.nodes)) {
            if (!node.trunk || node.pos.y < shape.base().y + 2 || node.pos.y > shape.leafLine() - 1) continue;
            if (inClearBand(node, shape)) continue;
            if (random.nextFloat() >= chance) continue;
            double angle = random.nextDouble() * Math.PI * 2;
            Vec3d step = new Vec3d(Math.cos(angle), -0.15, Math.sin(angle)).normalize();
            Node stub = tree.grow(node, step, false);
            stub.bare = true;
        }
    }

    // Bare twigs poking out and down from the lower crown branches
    private void addTwigs(TreeSkeleton tree, Random random, Shape shape) {
        for (Node node : new ArrayList<>(tree.nodes)) {
            if (node.trunk || node.bare || node.depth % 2 != 0 || node.pos.y > shape.crownMid() || node.pos.y < shape.leafLine() - 1) continue;
            if (inClearBand(node, shape)) continue;
            if (random.nextFloat() >= growth.twigChance() / 3) continue;
            Vec3d away = new Vec3d(node.pos.x - shape.base().x, 0, node.pos.z - shape.base().z);
            double angle = Math.atan2(away.z, away.x) + (random.nextDouble() - 0.5) * 1.6;
            Vec3d step = new Vec3d(Math.cos(angle), -0.4, Math.sin(angle)).normalize();
            Node twig = tree.grow(node, step, false);
            twig.bare = true;
        }
    }

    // Some trees keep a dead leader poking 1-2 blocks out of the top of the crown. Added after the leaf points
    // are taken, so the trunk top keeps its clump; always draws the same numbers so replans stay stable
    private void addTopSpike(TreeSkeleton tree, Random random) {
        boolean spike = random.nextFloat() < 0.3f;
        int length = 2 + random.nextInt(2);
        double tiltX = (random.nextDouble() - 0.5) * 0.4, tiltZ = (random.nextDouble() - 0.5) * 0.4;
        if (!spike || growth.snag()) return;
        Node top = null;
        for (Node node : tree.nodes) {
            if (node.trunk && !node.removed && (top == null || node.pos.y > top.pos.y)) top = node;
        }
        if (top == null) return;
        Vec3d step = new Vec3d(tiltX, 1, tiltZ).normalize();
        Node node = top;
        for (int i = 0; i < length; i++) {
            node = tree.grow(node, step, false);
            node.bare = true;
            node.radius = growth.twigRadius();
        }
    }

    // Old trees (and snags) lose some crown branches, leaving broken bare ends
    private void breakOldBranches(TreeSkeleton tree, Random random, float age) {
        float chance = Math.max(0, age - 0.7f) * 0.12f + (growth.snag() ? 0.05f : 0);
        if (chance <= 0) return;
        Set<Node> cuts = new HashSet<>();
        for (Node node : tree.nodes) {
            if (!node.trunk && !node.bare && node.depth > 2 && node.parent != null && !node.parent.trunk && random.nextFloat() < chance) cuts.add(node);
        }
        tree.cut(cuts);
    }

    protected static double horizontalDistance(Vec3d a, Vec3d b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }
}

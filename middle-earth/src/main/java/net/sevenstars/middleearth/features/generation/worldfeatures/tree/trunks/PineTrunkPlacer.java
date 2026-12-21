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
 * Pine family (pine, black pine, dry pine). A tall swaying trunk, bare up to the crown, with sparse irregular
 * whorls of upturned limbs that fork at the end; every limb node carries a pad, bigger at the ends. A young pine
 * is a cone with a low crown. With age it goes one of two ways: "layered" pines (Scots pine) keep their leader and
 * turn into 1-2 short near-level branches per level, alternating sides with air between, each holding a cloud
 * pad; the others (black pine) lose the leader and grow near-even climbing limbs, so the top flattens into an
 * umbrella (flat_top sets how far).
 */
public class PineTrunkPlacer extends ProceduralTreePlacer {
    public static final MapCodec<PineTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.intRange(0, 32).fieldOf("base_height").forGetter(p -> p.baseHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_a").forGetter(p -> p.firstRandomHeight),
                    Codec.intRange(0, 24).fieldOf("height_rand_b").forGetter(p -> p.secondRandomHeight),
                    Growth.CODEC.fieldOf("growth").forGetter(p -> p.growth),
                    Codec.floatRange(0f, 0.9f).fieldOf("crown_start").forGetter(p -> p.crownStart),
                    Codec.floatRange(0f, 0.9f).fieldOf("crown_start_old").forGetter(p -> p.crownStartOld),
                    Codec.floatRange(1f, 5f).fieldOf("whorl_spacing").forGetter(p -> p.whorlSpacing),
                    Codec.intRange(1, 6).fieldOf("limbs").forGetter(p -> p.limbs),
                    Codec.floatRange(1f, 9f).fieldOf("limb_length").forGetter(p -> p.limbLength),
                    Codec.floatRange(-0.5f, 2f).fieldOf("limb_rise").forGetter(p -> p.limbRise),
                    Codec.floatRange(0f, 0.9f).fieldOf("skip_chance").forGetter(p -> p.skipChance),
                    Codec.floatRange(0f, 1f).fieldOf("flat_top").forGetter(p -> p.flatTop),
                    Codec.floatRange(0f, 2f).fieldOf("sway").forGetter(p -> p.sway),
                    Codec.floatRange(0f, 1f).fieldOf("layered").forGetter(p -> p.layered)
            ).apply(instance, PineTrunkPlacer::new));

    protected final float crownStart;
    protected final float crownStartOld;
    protected final float whorlSpacing;
    protected final int limbs;
    protected final float limbLength;
    protected final float limbRise;
    protected final float skipChance;
    protected final float flatTop;
    protected final float sway;
    protected final float layered;

    public PineTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, float crownStart, float crownStartOld,
                           float whorlSpacing, int limbs, float limbLength, float limbRise, float skipChance, float flatTop, float sway, float layered) {
        super(baseHeight, firstRandomHeight, secondRandomHeight, growth);
        this.crownStart = crownStart;
        this.crownStartOld = crownStartOld;
        this.whorlSpacing = whorlSpacing;
        this.limbs = limbs;
        this.limbLength = limbLength;
        this.limbRise = limbRise;
        this.skipChance = skipChance;
        this.flatTop = flatTop;
        this.sway = sway;
        this.layered = layered;
    }

    // pine and conifer limbs stay well under the trunk's thickness, so whorls don't bulk the trunk out
    @Override
    protected double limbRatio() {
        return 0.5;
    }

    @Override
    protected TrunkPlacerType<?> getType() {
        return TreeGenerationME.PINE_TRUNK_PLACER;
    }

    @Override
    protected Shape grow(TreeSkeleton tree, Random random, int height, BlockPos start, float age) {
        long whorlSeed = random.nextLong();
        // one gentle bend in a single direction (never back and forth, which on a 1-wide trunk reads as zigzag
        // jogs); about sway blocks at the top of a 20-block pine, a little more on taller ones
        double bendAngle = random.nextDouble() * Math.PI * 2;
        double bendSize = sway * (0.5 + random.nextDouble() * 0.7) * Math.sqrt(height / 20.0);
        Vec3d bend = new Vec3d(Math.cos(bendAngle), 0, Math.sin(bendAngle)).multiply(bendSize);
        Vec3d base = new Vec3d(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);

        // how far this pine has turned into the layered style: none while young, fully by age 0.8
        double layer = layered * MathHelper.clamp((age - 0.35) / 0.45, 0, 1);
        // umbrella pines lose the leader when old: the trunk stops short and the top limbs take over
        int top = height - (int) Math.round(age > 0.6f ? (age - 0.6f) / 0.4f * height * 0.12f * (1 - layer) : 0);
        Node[] trunk = new Node[top + 1];
        trunk[0] = tree.add(base, null, true);
        for (int i = 1; i <= top; i++) {
            double f = (double) i / height;
            trunk[i] = tree.add(base.add(bend.multiply(f * f)).add(0, i, 0), trunk[i - 1], true);
        }

        int crownBottom = Math.max(1, Math.min(top - 1, Math.round(height * MathHelper.lerp(age, crownStart, crownStartOld))));
        double flat = flatTop * age * (1 - layer);
        double size = size(height);
        double length = limbLength * size;
        double shortLimb = Math.min(1.4, Math.sqrt(size));
        double y = crownBottom;
        double lastLevel = crownBottom;
        for (int w = 0; y < top; w++) {
            int i = (int) Math.round(y);
            Random whorl = Random.create(whorlSeed + w * 0x9E3779B97F4A7C15L);
            boolean skip = whorl.nextFloat() < skipChance;
            double t = (i - crownBottom) / (double) Math.max(1, top - crownBottom);
            // a cone when young, near-even limbs (slightly longer up top) for umbrella pines
            double profile = MathHelper.lerp(flat, 1 - t, 0.6 + 0.4 * t);
            double coneReach = Math.max(1, length * profile * (0.75 + 0.5 * whorl.nextDouble()));
            // layered branches hold their length most of the way up, then shorten sharply so the crown narrows to a tip
            double layerReach = Math.max(1, (1.5 + 2 * whorl.nextDouble()) * shortLimb * (1 - 0.75 * t * t));
            int whorlCount = Math.max(1, limbs + (whorl.nextFloat() < 0.35f ? (whorl.nextBoolean() ? 1 : -1) : 0));
            // in the layered style a level is one or two short level branches, turning half a circle each level
            boolean layerLevel = whorl.nextFloat() < layer;
            boolean pair = whorl.nextFloat() < 0.4f;
            double jitter = (whorl.nextDouble() - 0.5) * 1.2;
            int count = layerLevel ? (pair ? 2 : 1) : whorlCount;
            double startAngle = layerLevel ? w * Math.PI + jitter : whorl.nextDouble() * Math.PI * 2;
            double spacing = whorlSpacing * (0.7 + 0.6 * whorl.nextDouble()) * (1 + 0.35 * layer);
            // while turning layered, the old full whorls shrink toward the short layered reach, so no one plate dominates
            double reach = layerLevel ? layerReach : MathHelper.lerp(layer, coneReach, layerReach);
            double rise = layerLevel ? 0.1 : limbRise + flat * 0.5;
            double spread = layerLevel ? 2.2 : Math.PI * 2 / count;
            // never more than 3.5 blocks of bare trunk inside the crown
            if (!skip || i >= top - 1 || i - lastLevel > 3.5 - spacing) {
                lastLevel = i;
                for (int k = 0; k < count; k++) {
                    double angle = startAngle + spread * k + (whorl.nextDouble() - 0.5) * 0.9;
                    limb(tree, whorl, trunk[i], angle, reach, rise);
                }
            }
            y += spacing;
        }
        return new Shape(base, trunk[crownBottom].pos.y - 1, MathHelper.lerp(0.5, trunk[crownBottom].pos.y, trunk[top].pos.y));
    }

    // A pad on every limb node, a size bigger at the limb ends; the trunk top keeps a small one so the crown ends in a tip
    @Override
    protected List<FoliagePlacer.TreeNode> leafNodes(TreeSkeleton tree, Shape shape) {
        List<FoliagePlacer.TreeNode> foliage = new ArrayList<>();
        double topY = 0;
        for (Node node : tree.nodes) if (node.trunk && !node.removed) topY = Math.max(topY, node.pos.y);
        for (Node node : tree.nodes) {
            if (node.removed || node.bare || node.trunk && node.pos.y < shape.leafLine()) continue;
            // the top 4 blocks of the leader keep small pads, whatever the limb spacing, so the crown runs to a tip
            if (node.trunk && node.children > 0 && node.pos.y < topY - 4) continue;
            foliage.add(new FoliagePlacer.TreeNode(BlockPos.ofFloored(node.pos), node.children == 0 && !node.trunk ? 1 : 0, false));
        }
        return foliage;
    }

    // Climbs out at rise and levels off; forks into two short tips at the end
    private void limb(TreeSkeleton tree, Random random, Node from, double angle, double reach, double rise) {
        Vec3d dir = new Vec3d(Math.cos(angle), rise, Math.sin(angle)).normalize();
        int steps = (int) Math.ceil(reach);
        Node node = from;
        for (int s = 1; s <= steps; s++) {
            node = tree.grow(node, dir, false);
            dir = new Vec3d(dir.x, dir.y - 0.12, dir.z).normalize();
        }
        if (steps >= 3) {
            for (double side : new double[]{-0.7, 0.7}) {
                double a = angle + side + (random.nextDouble() - 0.5) * 0.4;
                Vec3d tipDir = new Vec3d(Math.cos(a), 0.45, Math.sin(a)).normalize();
                Node tip = node;
                for (int s = 0; s < Math.max(1, steps / 3); s++) tip = tree.grow(tip, tipDir, false);
            }
        }
    }
}

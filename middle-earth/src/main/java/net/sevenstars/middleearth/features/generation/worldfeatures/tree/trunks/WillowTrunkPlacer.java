package net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.foliage.FoliagePlacer;
import net.minecraft.world.gen.trunk.TrunkPlacerType;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeSkeleton.Node;
import net.sevenstars.middleearth.features.generation.gen.TreeGenerationME;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Weeping willow: a broadleaf (usually split low into a Y) whose crown tips each let down a hanging shoot,
 * a thin branch running straight down with a small leaf pad on every block, so the crown is hung with curtains.
 * Curtains reach "curtain" of the tree's height down and always stop short of the ground.
 */
public class WillowTrunkPlacer extends BroadleafTrunkPlacer {
    public static final MapCodec<WillowTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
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
                    Codec.floatRange(0f, 1f).fieldOf("split_chance").forGetter(p -> p.splitChance),
                    Codec.floatRange(0.1f, 0.9f).fieldOf("curtain").forGetter(p -> p.curtain)
            ).apply(instance, WillowTrunkPlacer::new));

    protected final float curtain;

    public WillowTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, Growth growth, float trunkRatio, float lean,
                             float kink, float crownRadius, float crownHeight, int attractors, float droop, float splitChance, float curtain) {
        super(baseHeight, firstRandomHeight, secondRandomHeight, growth, trunkRatio, lean, kink, crownRadius, crownHeight, attractors, droop,
                0f, splitChance, 0f);
        this.curtain = curtain;
    }

    @Override
    protected TrunkPlacerType<?> getType() {
        return TreeGenerationME.WILLOW_TRUNK_PLACER;
    }

    @Override
    protected Shape grow(TreeSkeleton tree, Random random, int height, BlockPos start, float age) {
        long curtainSeed = random.nextLong();
        Shape shape = super.grow(tree, random, height, start, age);
        Set<Node> parents = new HashSet<>();
        for (Node node : tree.nodes) if (node.parent != null) parents.add(node.parent);
        double floor = shape.base().y + 1.5;
        for (Node tip : new ArrayList<>(tree.nodes)) {
            if (tip.trunk || parents.contains(tip) || tip.pos.y < shape.leafLine()) continue;
            Random shoot = Random.create(curtainSeed ^ BlockPos.ofFloored(tip.pos).asLong());
            if (shoot.nextFloat() < 0.15f) continue;
            int length = (int) Math.min(tip.pos.y - floor, height * curtain * (0.6 + 0.4 * shoot.nextDouble()));
            Vec3d away = new Vec3d(tip.pos.x - shape.base().x, 0, tip.pos.z - shape.base().z);
            Vec3d out = away.lengthSquared() < 1e-4 ? Vec3d.ZERO : away.normalize().multiply(0.6);
            Node node = tip;
            for (int i = 0; i < length; i++) {
                node = tree.grow(node, i == 0 ? out.add(0, -0.8, 0) : new Vec3d(0, -1, 0), false);
                node.hanging = true;
            }
        }
        return shape;
    }

    // Every block of a hanging shoot carries a small pad; the rest of the crown as for any broadleaf
    @Override
    protected List<FoliagePlacer.TreeNode> leafNodes(TreeSkeleton tree, Shape shape) {
        List<FoliagePlacer.TreeNode> foliage = new ArrayList<>();
        for (Node node : tree.nodes) {
            if (node.removed || node.bare) continue;
            if (node.hanging) {
                foliage.add(new FoliagePlacer.TreeNode(BlockPos.ofFloored(node.pos), -1, false));
            } else if (node.pos.y >= shape.leafLine()) {
                if (node.children == 0) foliage.add(new FoliagePlacer.TreeNode(BlockPos.ofFloored(node.pos), 0, false));
                // the leaders inside the crown carry leaves too, so the middle never opens up
                else if (node.trunk && ((int) node.pos.y) % 2 == 0) foliage.add(new FoliagePlacer.TreeNode(BlockPos.ofFloored(node.pos), 0, false));
                else if (!node.trunk && node.radius < growth.twigRadius() * 1.8 && node.depth % 2 == 0) {
                    foliage.add(new FoliagePlacer.TreeNode(BlockPos.ofFloored(node.pos), -1, false));
                }
            }
        }
        return foliage;
    }
}

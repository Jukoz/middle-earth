package net.sevenstars.middleearth.features.generation.worldfeatures.tree.foliages;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.Fluids;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.intprovider.IntProvider;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.TestableWorld;
import net.minecraft.world.gen.feature.TreeFeature;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.foliage.FoliagePlacer;
import net.minecraft.world.gen.foliage.FoliagePlacerType;
import net.sevenstars.middleearth.features.generation.gen.TreeGenerationME;

import java.util.List;

/**
 * Small flattened, ragged leaf clumps (pads) sitting on each branch node; many overlapping clumps make the crown.
 * The leaf block comes from smooth 3D value noise over world position, so colours form patches
 * (repeat an entry in "leaves" to give it more weight).
 */
public class ClusterFoliagePlacer extends FoliagePlacer {
    private static final int MAX_STEPS = 5;
    public static final MapCodec<ClusterFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            fillFoliagePlacerFields(instance)
                    .and(Codec.floatRange(0.2f, 1.5f).fieldOf("flatness").forGetter(p -> p.flatness))
                    .and(Codec.floatRange(0f, 1f).fieldOf("hole_chance").forGetter(p -> p.holeChance))
                    .and(Codec.floatRange(1f, 16f).fieldOf("patch_size").forGetter(p -> p.patchSize))
                    .and(BlockState.CODEC.listOf().fieldOf("leaves").forGetter(p -> p.leaves))
                    .and(Codec.intRange(0, 8).optionalFieldOf("pad_depth", 8).forGetter(p -> p.padDepth))
                    .apply(instance, ClusterFoliagePlacer::new));

    protected final float flatness;
    protected final float holeChance;
    protected final float patchSize;
    protected final List<BlockState> leaves;
    protected final int padDepth; // leaves reach at most this far below their branch, so pads get flat bottoms

    public ClusterFoliagePlacer(IntProvider radius, IntProvider offset, float flatness, float holeChance, float patchSize, List<BlockState> leaves, int padDepth) {
        super(radius, offset);
        this.flatness = flatness;
        this.holeChance = holeChance;
        this.patchSize = patchSize;
        this.leaves = List.copyOf(leaves);
        this.padDepth = padDepth;
    }

    @Override
    protected FoliagePlacerType<?> getType() {
        return TreeGenerationME.CLUSTER_FOLIAGE;
    }

    @Override
    protected void generate(TestableWorld world, BlockPlacer placer, Random random, TreeFeatureConfig config, int trunkHeight,
                            TreeNode treeNode, int foliageHeight, int radius, int offset) {
        float r = Math.max(1, radius + treeNode.getFoliageRadius()) + random.nextFloat() * 0.8f;
        float ry = Math.max(1.1f, r * flatness);
        BlockPos center = treeNode.getCenter().up(offset);
        // clumps sit mostly above their branch
        float lift = ry * 0.35f;
        int reach = MathHelper.ceil(r);
        int up = MathHelper.ceil(ry + lift);
        int down = Math.min(padDepth, MathHelper.ceil(ry - lift));

        // Cells are visited nearest-first and a leaf is only kept when the cell one step back toward the branch
        // is kept too, so every leaf links to the branch through leaves (holes can't strand one, which would decay)
        int sizeX = reach * 2 + 1, sizeY = up + down + 1;
        boolean[] kept = new boolean[sizeX * sizeY * sizeX];
        BlockPos.Mutable pos = new BlockPos.Mutable();
        // never more than MAX_STEPS from the branch, so vanilla leaves (which count only the six faces) stay held
        int maxSteps = Math.min(MAX_STEPS, reach * 2 + Math.max(up, down));
        for (int steps = 0; steps <= maxSteps; steps++) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    int rest = steps - Math.abs(dx) - Math.abs(dz);
                    if (rest < 0) continue;
                    for (int dy : rest == 0 ? new int[]{0} : new int[]{-rest, rest}) {
                        if (dy < -down || dy > up) continue;
                        int index = ((dx + reach) * sizeY + (dy + down)) * sizeX + (dz + reach);
                        pos.set(center, dx, dy, dz);
                        if (steps == 0) {
                            kept[index] = true;
                            placeLeaf(world, placer, random, config, pos);
                            continue;
                        }
                        if (!keptTowardCenter(kept, dx, dy, dz, reach, down, sizeX, sizeY)) continue;
                        float ny = (dy - lift) / ry;
                        float d = (dx * dx + dz * dz) / (r * r) + ny * ny;
                        float edge = 0.75f + random.nextFloat() * 0.35f;
                        if (d > edge) continue;
                        if (d > 0.45f && random.nextFloat() < holeChance) continue;
                        kept[index] = placeLeaf(world, placer, random, config, pos);
                    }
                }
            }
        }
    }

    private static boolean keptTowardCenter(boolean[] kept, int dx, int dy, int dz, int reach, int down, int sizeX, int sizeY) {
        int ax = Math.abs(dx), ay = Math.abs(dy), az = Math.abs(dz);
        if (ax >= ay && ax >= az) dx -= Integer.signum(dx);
        else if (az >= ay) dz -= Integer.signum(dz);
        else dy -= Integer.signum(dy);
        return kept[((dx + reach) * sizeY + (dy + down)) * sizeX + (dz + reach)];
    }

    // True when the cell now holds this tree's leaves or wood, so the chain to the branch carries on through it
    private boolean placeLeaf(TestableWorld world, BlockPlacer placer, Random random, TreeFeatureConfig config, BlockPos pos) {
        if (placer.hasPlacedBlock(pos)) return true;
        if (!TreeFeature.canReplace(world, pos)) return world.testBlockState(pos, net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts::isTreeWood);
        BlockState state = leaves.isEmpty() ? config.foliageProvider.get(random, pos) : leaves.get(patchIndex(pos, leaves.size()));
        if (state.contains(Properties.WATERLOGGED)) {
            state = state.with(Properties.WATERLOGGED, world.testFluidState(pos, fluid -> fluid.isEqualAndStill(Fluids.WATER)));
        }
        placer.placeBlock(pos, state);
        return true;
    }

    private int patchIndex(BlockPos pos, int count) {
        if (count == 1) return 0;
        double v = valueNoise(pos.getX() / patchSize, pos.getY() / patchSize, pos.getZ() / patchSize);
        return MathHelper.clamp((int) (v * count), 0, count - 1);
    }

    // Trilinear value noise with smoothstep fade, in [0, 1)
    private static double valueNoise(double x, double y, double z) {
        int x0 = MathHelper.floor(x), y0 = MathHelper.floor(y), z0 = MathHelper.floor(z);
        double fx = fade(x - x0), fy = fade(y - y0), fz = fade(z - z0);
        double c00 = MathHelper.lerp(fx, lattice(x0, y0, z0), lattice(x0 + 1, y0, z0));
        double c10 = MathHelper.lerp(fx, lattice(x0, y0 + 1, z0), lattice(x0 + 1, y0 + 1, z0));
        double c01 = MathHelper.lerp(fx, lattice(x0, y0, z0 + 1), lattice(x0 + 1, y0, z0 + 1));
        double c11 = MathHelper.lerp(fx, lattice(x0, y0 + 1, z0 + 1), lattice(x0 + 1, y0 + 1, z0 + 1));
        return MathHelper.lerp(fz, MathHelper.lerp(fy, c00, c10), MathHelper.lerp(fy, c01, c11));
    }

    private static double fade(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double lattice(int x, int y, int z) {
        long h = MathHelper.hashCode(x, y, z) * 0x9E3779B97F4A7C15L;
        return ((h >>> 40) & 0xFFFFFF) / (double) 0x1000000;
    }

    @Override
    public int getRandomHeight(Random random, int trunkHeight, TreeFeatureConfig config) {
        return 3;
    }

    @Override
    protected boolean isInvalidForLeaves(Random random, int dx, int y, int dz, int radius, boolean giantTrunk) {
        return false;
    }
}

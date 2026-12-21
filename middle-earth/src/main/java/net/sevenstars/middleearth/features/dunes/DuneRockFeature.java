package net.sevenstars.middleearth.features.dunes;

import com.mojang.serialization.Codec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * A Tassili or Hoggar needle in the stone badlands: a leaning, wobbling column of layered dune rock, sometimes
 * with a wider cap over a waist the sand wind has cut, varnished dark where it stands proud. It stands only on level
 * ground, rooted below the lowest ground under it, so it never hangs out over a slope.
 */
public class DuneRockFeature extends Feature<DefaultFeatureConfig> {
    private static final int MAX_UNEVEN = 2, ROOT = 4;

    public DuneRockFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        BlockPos o = context.getOrigin();
        int phase = random.nextInt(6);
        int height = 10 + random.nextInt(23);
        double r0 = 2.5 + random.nextDouble() * 3;
        boolean cap = random.nextFloat() < 0.35f;
        // kept within 15 blocks of the origin, so every write lands in the chunks a feature may touch
        int reach = Math.min(14, (int) Math.ceil(r0 * (cap ? 1.4 : 1.1)) + 1);

        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int dx = -reach; dx <= reach; dx += reach) {
            for (int dz = -reach; dz <= reach; dz += reach) {
                int y = world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, o.getX() + dx, o.getZ() + dz) - 1;
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        if (high - low > MAX_UNEVEN) return false;
        if (!world.getBlockState(new BlockPos(o.getX(), low, o.getZ())).isIn(BlockTags.SAND)
                && !world.getBlockState(new BlockPos(o.getX(), low, o.getZ())).isOf(DuneBlocks.VARNISHED_DUNE_SANDSTONE)) return false;

        int ground = low;
        double leanX = (random.nextDouble() - 0.5) * 0.25, leanZ = (random.nextDouble() - 0.5) * 0.25;
        for (int y = ground - ROOT; y <= ground + height; y++) {
            double t = (y - ground) / (double) height;
            double r = r0 * (1 - 0.55 * Math.pow(Math.max(0, t), 1.3));
            // a waist cut by blown sand a third of the way up, and the cap overhanging it
            r *= 1 - 0.25 * Math.exp(-Math.pow((t - 0.35) / 0.12, 2));
            if (cap && t > 0.82) r = r0 * 0.75;
            double wobble = 0.6 * Math.sin(y * 0.9 + phase) + 0.4 * Math.sin(y * 0.37 + phase * 2);
            double cx = o.getX() + 0.5 + leanX * (y - ground), cz = o.getZ() + 0.5 + leanZ * (y - ground);
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double px = o.getX() + dx + 0.5 - cx, pz = o.getZ() + dz + 0.5 - cz;
                    double d = Math.sqrt(px * px + pz * pz);
                    double edge = r + wobble * 0.5 + 0.6 * Math.sin(Math.atan2(pz, px) * 3 + y * 0.2 + phase);
                    if (d > edge) continue;
                    BlockPos p = new BlockPos(o.getX() + dx, y, o.getZ() + dz);
                    if (!replaceable(world.getBlockState(p))) continue;
                    boolean skin = d > edge - 1.2 && y > ground + 1;
                    world.setBlockState(p, skin && (y + phase) % 5 != 0 ? DuneBlocks.VARNISHED_DUNE_SANDSTONE.getDefaultState() : stratum(y, phase), 2);
                }
            }
        }
        return true;
    }

    static BlockState stratum(int y, int phase) {
        int band = MathHelper.floorMod(y + phase, 7);
        return band < 3 ? DuneBlocks.DUNE_SANDSTONE.getDefaultState() : band < 5 ? DuneBlocks.DUNE_SAND_SLATE.getDefaultState()
                : band == 5 ? DuneBlocks.DUNE_SANDSTONE.getDefaultState() : DuneBlocks.VARNISHED_DUNE_SANDSTONE.getDefaultState();
    }

    private static boolean replaceable(BlockState s) {
        return s.isAir() || s.isIn(BlockTags.SAND) || s.isOf(Blocks.SANDSTONE) || s.isReplaceable()
                || s.isOf(DuneBlocks.DUNE_SAND_SLATE) || s.isOf(DuneBlocks.DUNE_SANDSTONE) || s.isOf(DuneBlocks.VARNISHED_DUNE_SANDSTONE);
    }
}

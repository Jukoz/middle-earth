package net.sevenstars.middleearth.features.khand;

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
 * A small sandstone butte on the Khand uplands: a flat-topped outcrop with steep, slightly stepped sides in
 * sandstone, smooth sandstone and terracotta bands, rooted below the lowest ground under it so it never overhangs.
 */
public class KhandButte extends Feature<DefaultFeatureConfig> {
    private static final int MAX_UNEVEN = 3, ROOT = 4;

    public KhandButte(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        BlockPos o = context.getOrigin();
        int phase = random.nextInt(8);
        int height = 6 + random.nextInt(9);
        double r0 = 4 + random.nextDouble() * 5;
        // within 15 blocks of the origin, so every write lands in the chunks a feature may touch
        int reach = Math.min(14, (int) Math.ceil(r0 * 1.2) + 1);

        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int dx = -reach; dx <= reach; dx += reach) {
            for (int dz = -reach; dz <= reach; dz += reach) {
                int y = world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, o.getX() + dx, o.getZ() + dz) - 1;
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }
        if (high - low > MAX_UNEVEN) return false;
        if (!world.getFluidState(new BlockPos(o.getX(), low + 1, o.getZ())).isEmpty()) return false;
        if (!world.getBlockState(new BlockPos(o.getX(), low, o.getZ())).isIn(BlockTags.DIRT)
                && !world.getBlockState(new BlockPos(o.getX(), low, o.getZ())).isOf(Blocks.SANDSTONE)) return false;

        int ground = low;
        for (int y = ground - ROOT; y <= ground + height; y++) {
            double t = Math.max(0, (y - ground) / (double) height);
            // steep sides that narrow in two shallow steps, a flat top
            double r = r0 * (1 - 0.12 * Math.floor(t * 3));
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double angle = Math.atan2(dz, dx);
                    double edge = r + 0.9 * Math.sin(angle * 3 + phase) + 0.5 * Math.sin(angle * 7 + y * 0.3);
                    if (Math.sqrt(dx * dx + dz * dz) > edge) continue;
                    BlockPos p = new BlockPos(o.getX() + dx, y, o.getZ() + dz);
                    if (!replaceable(world.getBlockState(p))) continue;
                    world.setBlockState(p, stratum(y, phase), 2);
                }
            }
        }
        return true;
    }

    private static BlockState stratum(int y, int phase) {
        int band = MathHelper.floorMod(y + phase, 6);
        return band < 3 ? Blocks.SANDSTONE.getDefaultState() : band < 5 ? Blocks.SMOOTH_SANDSTONE.getDefaultState()
                : Blocks.TERRACOTTA.getDefaultState();
    }

    private static boolean replaceable(BlockState s) {
        if (!s.getFluidState().isEmpty()) return false;
        return s.isAir() || s.isReplaceable() || s.isIn(BlockTags.DIRT) || s.isIn(BlockTags.SAND) || s.isOf(Blocks.SANDSTONE)
                || s.isOf(Blocks.GRAVEL) || s.isIn(BlockTags.BASE_STONE_OVERWORLD);
    }
}

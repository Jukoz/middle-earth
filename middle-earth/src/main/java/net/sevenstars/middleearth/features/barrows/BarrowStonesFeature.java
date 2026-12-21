package net.sevenstars.middleearth.features.barrows;

import com.mojang.serialization.Codec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * The standing stones of the Barrow-downs, only ever on the crown of a down: most often a single stone
 * "like a pillar" on a hilltop, sometimes a ring of stones like jagged teeth round a crown (FR, Fog on the Barrow-downs).
 */
public class BarrowStonesFeature extends Feature<DefaultFeatureConfig> {
    public BarrowStonesFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        BlockPos o = context.getOrigin();
        int top = ground(world, o.getX(), o.getZ());
        // the crown: nothing around rises above it
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            if (ground(world, o.getX() + (int) Math.round(Math.cos(a) * 10), o.getZ() + (int) Math.round(Math.sin(a) * 10)) > top) return false;
        }
        // and it is a real rise, not flat ground: the land 24 blocks out lies at least 3 lower on average
        int fall = 0;
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + Math.PI / 4;
            fall += top - ground(world, o.getX() + (int) Math.round(Math.cos(a) * 14), o.getZ() + (int) Math.round(Math.sin(a) * 14));
        }
        if (fall < 12) return false;
        if (random.nextFloat() < 0.3f) {
            int r = 5 + random.nextInt(3), n = 7 + random.nextInt(5);
            double start = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < n; i++) {
                if (random.nextFloat() < 0.15f) continue; // fallen or taken
                double a = start + i * Math.PI * 2 / n + (random.nextDouble() - 0.5) * 0.2;
                int x = o.getX() + (int) Math.round(Math.cos(a) * r), z = o.getZ() + (int) Math.round(Math.sin(a) * r);
                stone(world, random, x, z, 2 + random.nextInt(3), false);
            }
        } else {
            stone(world, random, o.getX(), o.getZ(), 3 + random.nextInt(3), random.nextBoolean());
        }
        return true;
    }

    private static int ground(StructureWorldAccess world, int x, int z) {
        return world.getTopY(Heightmap.Type.WORLD_SURFACE_WG, x, z);
    }

    private static void stone(StructureWorldAccess world, Random random, int x, int z, int height, boolean broad) {
        int y0 = ground(world, x, z) - 1;
        int wide = broad ? 2 : 1;
        boolean alongX = random.nextBoolean();
        for (int w = 0; w < wide; w++) {
            int sx = x + (alongX ? w : 0), sz = z + (alongX ? 0 : w);
            int h = w == 0 ? height : height - 1 - random.nextInt(2);
            for (int y = y0; y < y0 + 1 + h; y++) {
                BlockPos p = new BlockPos(sx, y, sz);
                BlockState now = world.getBlockState(p);
                if (y > y0 && !now.isAir() && !now.isReplaceable()) break;
                world.setBlockState(p, pick(random, y - y0, h), 2);
            }
        }
    }

    // grey weathered stone, lichen-green low down where the turf meets it
    private static BlockState pick(Random random, int k, int h) {
        if (k <= 1 && random.nextFloat() < 0.4f) return Blocks.MOSSY_COBBLESTONE.getDefaultState();
        if (k == h && random.nextFloat() < 0.3f) return Blocks.COBBLESTONE.getDefaultState();
        return random.nextFloat() < 0.25f ? Blocks.ANDESITE.getDefaultState() : Blocks.STONE.getDefaultState();
    }
}

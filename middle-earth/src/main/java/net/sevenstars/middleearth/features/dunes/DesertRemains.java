package net.sevenstars.middleearth.features.dunes;

import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.special.SkeletonBlock;
import net.sevenstars.middleearth.block.special.remains.ArmedRemains;
import net.sevenstars.middleearth.features.generation.chunkgen.map.HaradDesert;

/**
 * A lost traveller in the Harad desert: a skeleton lying on the sand wearing worn gear from the desert_wanderer
 * remains tables, now and then an orc raider, and rarely two or three together where a caravan died. A third lie already
 * drifted over. Sandstorms bury and uncover them (DesertWeather) with the same small sand mound.
 */
public class DesertRemains extends Feature<DefaultFeatureConfig> {
    // poses that lie on the ground (1 sits up, used only against badlands rock)
    private static final int[] LYING = {2, 3, 4, 5, 6, 7, 8};
    private static final float ORC = 1 / 8f, CARAVAN = 0.1f, BURIED = 1 / 3f;

    public DesertRemains(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        BlockPos o = context.getOrigin();
        if (HaradDesert.nearOasis(o.getX(), o.getZ())) return false;
        int count = random.nextFloat() < CARAVAN ? 2 + random.nextInt(2) : 1;
        boolean placed = false;
        for (int i = 0; i < count; i++) {
            int x = o.getX() + (i == 0 ? 0 : random.nextInt(11) - 5), z = o.getZ() + (i == 0 ? 0 : random.nextInt(11) - 5);
            placed |= one(world, random, new BlockPos(x, world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, x, z), z));
        }
        return placed;
    }

    private static boolean one(StructureWorldAccess world, Random random, BlockPos pos) {
        if (!world.getBlockState(pos).isAir() || !ground(world.getBlockState(pos.down()))) return false;
        // level enough that the bones lie on the sand, not over a step
        for (Direction d : Direction.Type.HORIZONTAL) {
            int y = world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, pos.getX() + d.getOffsetX(), pos.getZ() + d.getOffsetZ());
            if (Math.abs(y - pos.getY()) > 1) return false;
        }
        Block block = random.nextFloat() < ORC ? DecorativeBlockRegistryME.ORC_SKELETON : DecorativeBlockRegistryME.SKELETON;
        int pose = isRock(world, pos) && random.nextBoolean() ? 1 : LYING[random.nextInt(LYING.length)];
        BlockState state = block.getDefaultState().with(SkeletonBlock.POSE, pose)
                .with(SkeletonBlock.HORIZONTAL_FACING, Direction.Type.HORIZONTAL.random(random));
        if (!ArmedRemains.place(world, pos, state, ArmedRemains.DESERT_WANDERER, random)) return false;
        if (random.nextFloat() < BURIED) bury(world, pos);
        return true;
    }

    private static boolean isRock(StructureWorldAccess world, BlockPos pos) {
        for (Direction d : Direction.Type.HORIZONTAL) {
            BlockState s = world.getBlockState(pos.offset(d));
            if (s.isOf(DuneBlocks.VARNISHED_DUNE_SANDSTONE) || s.isOf(DuneBlocks.DUNE_SANDSTONE)) return true;
        }
        return false;
    }

    private static boolean ground(BlockState s) {
        return s.isIn(BlockTags.SAND) || s.isOf(DuneBlocks.VARNISHED_DUNE_SANDSTONE) || s.isOf(DuneBlocks.DUNE_SANDSTONE);
    }

    /** remains with sand over them */
    public static boolean buried(WorldAccess world, BlockPos pos) {
        return world.getBlockState(pos.up()).isIn(BlockTags.SAND);
    }

    /** drifts a mound over the remains: sand on top, and on each open side that has ground under it */
    public static void bury(WorldAccess world, BlockPos pos) {
        if (world.getBlockState(pos.up()).isAir()) world.setBlockState(pos.up(), Blocks.SAND.getDefaultState(), Block.NOTIFY_ALL);
        for (Direction d : Direction.Type.HORIZONTAL) {
            BlockPos side = pos.offset(d);
            if (world.getBlockState(side).isAir() && world.getBlockState(side.down()).isSolidBlock(world, side.down()))
                world.setBlockState(side, Blocks.SAND.getDefaultState(), Block.NOTIFY_ALL);
        }
    }

    /** blows the mound away: the sand over the remains, and beside them where open sky shows it is drift, not dune */
    public static void uncover(WorldAccess world, BlockPos pos) {
        if (world.getBlockState(pos.up(2)).isAir() && buried(world, pos)) world.setBlockState(pos.up(), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        for (Direction d : Direction.Type.HORIZONTAL) {
            BlockPos side = pos.offset(d);
            if (world.getBlockState(side).isIn(BlockTags.SAND) && world.getBlockState(side.up()).isAir())
                world.setBlockState(side, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        }
    }
}

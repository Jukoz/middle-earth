package net.sevenstars.middleearth.features.khand;

import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.special.SkeletonBlock;
import net.sevenstars.middleearth.block.special.remains.ArmedRemains;

/**
 * The dead of the old war roads across Khand, where Variags marched with the Wainriders and later to Sauron's wars:
 * a lone skeleton on the steppe in Mordor-made, bronze or plain gear (khand_war_road), sometimes an orc, rarely a few together.
 */
public class KhandRemains extends Feature<DefaultFeatureConfig> {
    private static final int[] LYING = {2, 3, 4, 5, 6, 7, 8};
    private static final float ORC = 1 / 4f, GROUP = 0.08f;
    private static final Identifier SITE = ArmedRemains.site("khand_war_road");

    public KhandRemains(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        BlockPos o = context.getOrigin();
        int count = random.nextFloat() < GROUP ? 2 + random.nextInt(2) : 1;
        boolean placed = false;
        for (int i = 0; i < count; i++) {
            int x = o.getX() + (i == 0 ? 0 : random.nextInt(9) - 4), z = o.getZ() + (i == 0 ? 0 : random.nextInt(9) - 4);
            placed |= one(world, random, new BlockPos(x, world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, x, z), z));
        }
        return placed;
    }

    private static boolean one(StructureWorldAccess world, Random random, BlockPos pos) {
        if (!world.getBlockState(pos).isAir() || !ground(world.getBlockState(pos.down()))) return false;
        for (Direction d : Direction.Type.HORIZONTAL) {
            int y = world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, pos.getX() + d.getOffsetX(), pos.getZ() + d.getOffsetZ());
            if (Math.abs(y - pos.getY()) > 1) return false;
        }
        Block block = random.nextFloat() < ORC ? DecorativeBlockRegistryME.ORC_SKELETON : DecorativeBlockRegistryME.SKELETON;
        BlockState state = block.getDefaultState().with(SkeletonBlock.POSE, LYING[random.nextInt(LYING.length)])
                .with(SkeletonBlock.HORIZONTAL_FACING, Direction.Type.HORIZONTAL.random(random));
        return ArmedRemains.place(world, pos, state, SITE, random);
    }

    private static boolean ground(BlockState s) {
        return s.isIn(BlockTags.DIRT) || s.isIn(BlockTags.SAND) || s.isOf(Blocks.SANDSTONE) || s.isOf(Blocks.TERRACOTTA);
    }
}

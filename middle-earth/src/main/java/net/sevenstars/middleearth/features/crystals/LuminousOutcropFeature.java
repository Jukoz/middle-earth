package net.sevenstars.middleearth.features.crystals;

import com.mojang.serialization.Codec;
import net.minecraft.block.AmethystClusterBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.PillarBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;

import java.util.ArrayList;
import java.util.List;

/**
 * A luminous crystal outcrop on an Izheraban cave floor or ceiling: a patch of Luminous Izheraban (wrapping one block
 * down any exposed edge), 3-6 crystal columns 1-3 tall, tallest near the middle, capped with clusters or large buds,
 * and small and medium buds scattered between them. Ceiling outcrops are the same, hanging down.
 */
public class LuminousOutcropFeature extends Feature<DefaultFeatureConfig> {
    private static final int SCAN = 12;

    public LuminousOutcropFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        Random random = context.getRandom();
        Direction grow = random.nextBoolean() ? Direction.UP : Direction.DOWN;
        Direction into = grow.getOpposite();

        BlockPos anchor = null;
        for (int i = 0; i <= SCAN * 2 && anchor == null; i++) {
            BlockPos p = context.getOrigin().offset(into, i - SCAN);
            if (world.isAir(p) && isHost(world.getBlockState(p.offset(into)))) anchor = p;
        }
        if (anchor == null) return false;
        for (int k = 1; k < 4; k++) {
            if (!world.isAir(anchor.offset(grow, k))) return false;
        }

        // the open cells just above (or below) the patch, and how far each is from the middle
        int r = 2 + random.nextInt(2);
        List<BlockPos> cells = new ArrayList<>();
        List<Double> dists = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r + random.nextInt(2)) continue;
                for (int k = 2; k >= -2; k--) {
                    BlockPos q = anchor.add(dx, 0, dz).offset(grow, k);
                    if (world.isAir(q) && isHost(world.getBlockState(q.offset(into)))) {
                        cells.add(q);
                        dists.add(Math.sqrt(dx * dx + dz * dz));
                        break;
                    }
                }
            }
        }
        if (cells.size() < 5) return false;

        BlockState luminous = LuminousBlocks.LUMINOUS_IZHERABAN.getDefaultState();
        for (BlockPos cell : cells) {
            BlockPos host = cell.offset(into);
            set(world, host, luminous);
            BlockPos below = host.offset(into);
            if (random.nextBoolean() && isHost(world.getBlockState(below)) && exposedSide(world, below)) set(world, below, luminous);
        }

        boolean[] used = new boolean[cells.size()];
        int columns = 3 + random.nextInt(4);
        for (int attempt = 0; attempt < columns * 4 && columns > 0; attempt++) {
            int i = random.nextInt(cells.size());
            if (used[i]) continue;
            used[i] = true;
            columns--;
            double d = dists.get(i);
            int height = 1 + random.nextInt(d <= 1.0 ? 3 : d <= 2.0 ? 2 : 1);
            BlockPos top = null;
            for (int j = 0; j < height; j++) {
                BlockPos c = cells.get(i).offset(grow, j);
                if (!world.isAir(c)) break;
                boolean stoneFoot = j == 0 && height > 1 && random.nextInt(3) == 0;
                set(world, c, stoneFoot ? luminous : LuminousBlocks.LUMINOUS_CRYSTAL_BLOCK.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.Y));
                top = c;
            }
            if (top != null && random.nextInt(10) < 7) {
                BlockPos cap = top.offset(grow);
                if (world.isAir(cap)) set(world, cap, bud(random.nextInt(5) < 3 ? LuminousBlocks.LUMINOUS_CRYSTAL_CLUSTER : LuminousBlocks.LARGE_LUMINOUS_BUD, grow));
            }
        }

        for (int i = 0; i < cells.size(); i++) {
            if (used[i] || random.nextInt(100) >= 45 || !world.isAir(cells.get(i))) continue;
            set(world, cells.get(i), bud(random.nextInt(5) < 3 ? LuminousBlocks.SMALL_LUMINOUS_BUD : LuminousBlocks.MEDIUM_LUMINOUS_BUD, grow));
        }
        return true;
    }

    private static boolean isHost(BlockState state) {
        return state.isOf(StoneBlockSetRegistryME.IZHERABAN_SET.baseBlocks.base()) || state.isOf(StoneBlockSetRegistryME.IZHERABAN_SET.oldBlocks.base());
    }

    private static boolean exposedSide(StructureWorldAccess world, BlockPos pos) {
        for (Direction d : Direction.Type.HORIZONTAL) {
            if (world.isAir(pos.offset(d))) return true;
        }
        return false;
    }

    private static BlockState bud(Block block, Direction facing) {
        return block.getDefaultState().with(AmethystClusterBlock.FACING, facing);
    }

    private static void set(StructureWorldAccess world, BlockPos pos, BlockState state) {
        world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
    }
}

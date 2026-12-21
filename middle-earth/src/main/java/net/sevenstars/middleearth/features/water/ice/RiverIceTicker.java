package net.sevenstars.middleearth.features.water.ice;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SnowBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.weather.Climate;
import net.sevenstars.middleearth.common.weather.WeatherSetup;
import net.sevenstars.middleearth.config.WeatherConfigME;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;

import java.util.Objects;

/**
 * Puts RiverIce's rule into the world under a fixed budget. Each server tick a set number of water columns, spread
 * over the ticking chunks, move straight to what the season asks of them: sheet ice, a pan, or open water. A chunk
 * that has held weather ice remembers the day it was last brought up to date; when it loads on a later day (or when a
 * chunk with none loads in hard cold) every column of it is caught up from a queue drained a few chunks a tick, so
 * land nobody visited still freezes and thaws with the calendar. Nothing here ever loads a chunk: unloaded
 * neighbours count as open water.
 */
public final class RiverIceTicker {
    public static final AttachmentType<Long> ICE_DAY = AttachmentRegistry.create(MiddleEarth.id("water_ice_day"),
            builder -> builder.persistent(Codec.LONG));

    private static final int SCAN = 6;
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    // a column's turn comes at most every ~8 chunk ticks, however few chunks are loaded
    private static final double MAX_PER_CHUNK = 0.125;

    private static final LongArrayFIFOQueue QUEUE = new LongArrayFIFOQueue();
    private static final LongOpenHashSet QUEUED = new LongOpenHashSet();
    private static int chunksLastTick = 1, chunksThisTick;
    private static long tickMark = Long.MIN_VALUE;

    private RiverIceTicker() {
    }

    public static void register() {
        ServerChunkEvents.CHUNK_LOAD.register(RiverIceTicker::onLoad);
        ServerTickEvents.END_WORLD_TICK.register(RiverIceTicker::drain);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            QUEUE.clear();
            QUEUED.clear();
        });
    }

    /** from ServerWorld.tickChunk: this chunk's share of the tick's column budget */
    public static void onChunkTick(ServerWorld world, WorldChunk chunk, int randomTickSpeed) {
        if (randomTickSpeed <= 0 || WeatherConfigME.ICE_TICK_BUDGET <= 0 || !DimensionRegistryME.isInMiddleEarth(world)) return;
        long now = world.getTime();
        if (now != tickMark) {
            chunksLastTick = Math.max(1, chunksThisTick);
            chunksThisTick = 0;
            tickMark = now;
        }
        chunksThisTick++;
        double share = Math.min((double) WeatherConfigME.ICE_TICK_BUDGET / chunksLastTick, MAX_PER_CHUNK * randomTickSpeed / 3.0);
        int n = (int) share;
        if (world.random.nextDouble() < share - n) n++;
        int sx = chunk.getPos().getStartX(), sz = chunk.getPos().getStartZ();
        for (int i = 0; i < n; i++) {
            int r = world.random.nextInt(256);
            if (column(world, chunk, sx + (r & 15), sz + (r >> 4))) mark(world, chunk);
        }
    }

    private static long day(ServerWorld world) {
        return Math.floorDiv(world.getTimeOfDay(), 24000L);
    }

    private static void mark(ServerWorld world, WorldChunk chunk) {
        Long day = day(world);
        if (!Objects.equals(chunk.getAttached(ICE_DAY), day)) chunk.setAttached(ICE_DAY, day);
    }

    private static void onLoad(ServerWorld world, WorldChunk chunk) {
        if (WeatherConfigME.ICE_CATCH_UP_BUDGET <= 0 || !DimensionRegistryME.isInMiddleEarth(world)) return;
        Long last = chunk.getAttached(ICE_DAY);
        if (last != null && last == day(world)) return;
        if (last == null && !couldFreeze(world, chunk)) return;
        long key = chunk.getPos().toLong();
        if (QUEUED.add(key)) QUEUE.enqueue(key);
    }

    // whether water anywhere in a chunk with no weather ice could start freezing now: its highest ground, and the
    // colder of still and running water there
    private static boolean couldFreeze(ServerWorld world, WorldChunk chunk) {
        ChunkPos p = chunk.getPos();
        int top = Integer.MIN_VALUE;
        for (int i = 0; i < 5; i++) {
            int lx = i == 4 ? 8 : (i & 1) * 15, lz = i == 4 ? 8 : (i >> 1) * 15;
            top = Math.max(top, chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, lx, lz));
        }
        double x = p.getCenterX(), z = p.getCenterZ();
        long tick = world.getTime(), tod = world.getTimeOfDay();
        float t = Math.min(RiverIce.waterTemp(x, top, z, RiverIce.Water.POND, tick, tod, true),
                RiverIce.waterTemp(x, top, z, RiverIce.Water.RIVER, tick, tod, true));
        float limit = Math.max(WeatherConfigME.POND_FREEZE_TEMP, Math.max(WeatherConfigME.RIVER_FREEZE_TEMP, WeatherConfigME.RAPIDS_FREEZE_TEMP));
        return t <= limit + 1;
    }

    private static void drain(ServerWorld world) {
        if (QUEUE.isEmpty() || !DimensionRegistryME.isInMiddleEarth(world)) return;
        int budget = WeatherConfigME.ICE_CATCH_UP_BUDGET;
        while (budget > 0 && !QUEUE.isEmpty()) {
            long key = QUEUE.dequeueLong();
            QUEUED.remove(key);
            WorldChunk chunk = world.getChunkManager().getWorldChunk(ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key));
            if (chunk == null) continue;
            budget -= 256;
            int sx = chunk.getPos().getStartX(), sz = chunk.getPos().getStartZ();
            boolean holds = false;
            for (int i = 0; i < 256; i++) holds |= column(world, chunk, sx + (i & 15), sz + (i >> 4));
            if (holds) mark(world, chunk);
            else if (chunk.hasAttached(ICE_DAY)) chunk.removeAttached(ICE_DAY);
        }
    }

    /** brings one column to what the weather asks; true if it holds weather ice or a pan afterwards */
    static boolean column(ServerWorld world, WorldChunk chunk, int x, int z) {
        BlockPos.Mutable pos = new BlockPos.Mutable(x, chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, x & 15, z & 15), z);
        BlockState top = chunk.getBlockState(pos);
        if (top.getBlock() instanceof SnowBlock) top = chunk.getBlockState(pos.move(0, -1, 0));
        RiverIce.Stage now;
        BlockPos water;
        if (top.isOf(RiverIceBlocks.ICE_PAN)) {
            now = RiverIce.Stage.PAN;
            water = pos.down();
        } else if (top.isOf(RiverIceBlocks.SHEET_ICE) || top.isOf(Blocks.ICE) && chunk.getBlockState(pos.down()).isOf(Blocks.WATER)) {
            // vanilla ice lying on water is the weather's too (frozen before this rule, or by worldgen), so it thaws
            now = RiverIce.Stage.ICE;
            water = pos.toImmutable();
        } else if (top.isOf(Blocks.WATER) && top.getFluidState().isStill()) {
            now = RiverIce.Stage.OPEN;
            water = pos.toImmutable();
        } else return false;

        RiverIce.Water kind = RiverIce.classify(x, z);
        if (kind == null) return now != RiverIce.Stage.OPEN;
        float t = temperature(world, water, kind);
        if (!RiverIce.mayFreeze(kind, t - RiverIce.THAW_MARGIN)) {
            if (now != RiverIce.Stage.OPEN) clear(world, water, now);
            return false;
        }
        int[] banks = banks(world, water);
        RiverIce.Stage want = RiverIce.target(kind, t, banks[0], banks[1], x, z);
        RiverIce.Stage keep = RiverIce.target(kind, t - RiverIce.THAW_MARGIN, banks[0], banks[1], x, z);
        switch (now) {
            case OPEN -> {
                if (want == RiverIce.Stage.ICE) {
                    world.setBlockState(water, RiverIceBlocks.SHEET_ICE.getDefaultState(), Block.NOTIFY_ALL);
                    return true;
                }
                if (want == RiverIce.Stage.PAN && world.getBlockState(water.up()).isAir()) {
                    BlockState pan = IcePanBlock.drifting(RiverIceBlocks.ICE_PAN.getDefaultState().with(IcePanBlock.SIZE, RiverIce.panSize(x, z)),
                            x, z, net.minecraft.util.math.Direction.SOUTH);
                    world.setBlockState(water.up(), pan, Block.NOTIFY_ALL);
                    return true;
                }
                return false;
            }
            case PAN -> {
                if (want == RiverIce.Stage.ICE) {
                    world.setBlockState(water.up(), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                    if (world.getBlockState(water).isOf(Blocks.WATER))
                        world.setBlockState(water, RiverIceBlocks.SHEET_ICE.getDefaultState(), Block.NOTIFY_ALL);
                    return true;
                }
                if (keep == RiverIce.Stage.OPEN) {
                    clear(world, water, now);
                    return false;
                }
                return true;
            }
            default -> {
                if (keep != RiverIce.Stage.ICE) {
                    clear(world, water, now);
                    return false;
                }
                return true;
            }
        }
    }

    // the air over the water, unless the biome never freezes or a lamp or fire warms it
    private static float temperature(ServerWorld world, BlockPos water, RiverIce.Water kind) {
        Biome biome = world.getBiome(water).value();
        if (WeatherSetup.OPEN_SEA.contains(biome) || !biome.hasPrecipitation()) return 99;
        BlockPos above = water.up();
        if (world.getLightLevel(LightType.BLOCK, above) >= 10) return 99;
        return RiverIce.waterTemp(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, kind, world.getTime(), world.getTimeOfDay(), true)
                + Climate.fireWarmth(world, above);
    }

    private static void clear(ServerWorld world, BlockPos water, RiverIce.Stage now) {
        if (now == RiverIce.Stage.PAN) {
            world.setBlockState(water.up(), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            return;
        }
        world.setBlockState(water, Blocks.WATER.getDefaultState(), Block.NOTIFY_ALL);
        // snow that lay on the ice goes with it
        if (world.getBlockState(water.up()).getBlock() instanceof SnowBlock)
            world.setBlockState(water.up(), Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
    }

    // {blocks to the nearest bank in any of 8 directions (1 = touching), water blocks across the narrower axis}
    private static int[] banks(ServerWorld world, BlockPos water) {
        int[] d = new int[DIRS.length];
        WorldChunk cached = null;
        BlockPos.Mutable m = new BlockPos.Mutable();
        int y = water.getY();
        for (int i = 0; i < DIRS.length; i++) {
            d[i] = SCAN + 1;
            for (int k = 1; k <= SCAN; k++) {
                int x = water.getX() + DIRS[i][0] * k, z = water.getZ() + DIRS[i][1] * k;
                if (cached == null || cached.getPos().x != x >> 4 || cached.getPos().z != z >> 4)
                    cached = world.getChunkManager().getWorldChunk(x >> 4, z >> 4);
                if (cached == null) continue;
                BlockState s = cached.getBlockState(m.set(x, y, z));
                if (!s.isOf(Blocks.WATER) && !s.isOf(RiverIceBlocks.SHEET_ICE)) {
                    d[i] = k;
                    break;
                }
            }
        }
        int bank = SCAN + 1;
        for (int v : d) bank = Math.min(bank, v);
        int width = Math.min(d[0] + d[1] - 1, d[2] + d[3] - 1);
        return new int[]{bank, width};
    }
}

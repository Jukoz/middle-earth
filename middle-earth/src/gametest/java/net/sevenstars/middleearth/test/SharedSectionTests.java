package net.sevenstars.middleearth.test;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettedContainer;
import net.minecraft.world.chunk.PalettesFactory;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.WrapperProtoChunk;

import java.lang.reflect.Field;

/**
 * One-value sections share their palette data (SharedSlices). These check that a write into one section never shows
 * up in another: for one-value sections read from a chunk packet (the client path), for new sections and for sections
 * in loaded server chunks. Leak checks come first, so they run whether or not the data was shared.
 */
public class SharedSectionTests {

    @GameTest
    public void packetSectionsStayPrivate(TestContext context) {
        PalettesFactory factory = PalettesFactory.fromRegistryManager(context.getWorld().getRegistryManager());
        checkPacketPair(context, factory, Blocks.AIR.getDefaultState(), Blocks.STONE.getDefaultState());
        checkPacketPair(context, factory, Blocks.STONE.getDefaultState(), Blocks.AIR.getDefaultState());
        context.complete();
    }

    private static void checkPacketPair(TestContext context, PalettesFactory factory, BlockState fill, BlockState write) {
        ChunkSection a = read(factory, fill);
        ChunkSection b = read(factory, fill);
        Object dataA = data(a.getBlockStateContainer());
        Object dataB = data(b.getBlockStateContainer());
        String sharing = describe(dataA) + " vs " + describe(dataB);
        boolean shared = dataA != null && dataA == dataB;

        a.setBlockState(1, 2, 3, write, false);
        context.assertTrue(a.getBlockState(1, 2, 3) == write, "the written section did not take the write");
        context.assertTrue(a.getBlockState(0, 0, 0) == fill, "the write changed the rest of its own section");
        context.assertTrue(b.getBlockState(1, 2, 3) == fill, "a write into one shared section changed another");
        context.assertTrue(read(factory, fill).getBlockState(1, 2, 3) == fill, "a later read picked up another section's write");
        b.setBlockState(1, 2, 3, write, false);
        b.setBlockState(1, 2, 3, fill, false);
        context.assertTrue(read(factory, fill).getBlockState(1, 2, 3) == fill, "writing and restoring a section leaked");
        context.assertTrue(shared, "two one-value sections read from packets should share their data: " + sharing);
    }

    // a one-value section as a server sends it: block count, a zero-bit block container and the biomes
    private static ChunkSection read(PalettesFactory factory, BlockState fill) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        buf.writeShort(fill.isAir() ? 0 : 4096);
        buf.writeByte(0);
        buf.writeVarInt(Block.getRawIdFromState(fill));
        new ChunkSection(factory).getBiomeContainer().writePacket(buf);
        ChunkSection section = new ChunkSection(factory);
        section.readDataPacket(buf);
        return section;
    }

    @GameTest
    public void newSectionsStayPrivate(TestContext context) {
        PalettesFactory factory = PalettesFactory.fromRegistryManager(context.getWorld().getRegistryManager());
        ChunkSection a = new ChunkSection(factory);
        ChunkSection b = new ChunkSection(factory);
        a.setBlockState(4, 5, 6, Blocks.STONE.getDefaultState(), false);
        context.assertTrue(a.getBlockState(4, 5, 6).isOf(Blocks.STONE), "the written section did not take the write");
        context.assertTrue(b.getBlockState(4, 5, 6).isAir(), "a write into one new section changed another");
        context.assertTrue(new ChunkSection(factory).getBlockState(4, 5, 6).isAir(), "a write leaked into later new sections");
        context.complete();
    }

    @GameTest
    public void worldSectionsStayPrivate(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN);
        BlockPos first = new BlockPos(origin.getX(), world.getTopYInclusive() - 4, origin.getZ());
        BlockPos second = first.east(16);
        context.assertTrue(world.getBlockState(first).isAir() && world.getBlockState(second).isAir(),
                "the test needs two empty sections");
        world.setBlockState(first, Blocks.STONE.getDefaultState());
        context.assertTrue(world.getBlockState(first).isOf(Blocks.STONE), "the block was not placed");
        context.assertTrue(world.getBlockState(second).isAir(), "a block placed in one chunk appeared in another");
        world.setBlockState(first, Blocks.AIR.getDefaultState());
        context.assertTrue(world.getBlockState(second).isAir(), "removing the block changed another chunk");
        context.complete();
    }

    private static String describe(Object data) {
        if (!(data instanceof PalettedContainer.Data<?> d)) return String.valueOf(data);
        return Integer.toHexString(System.identityHashCode(d)) + "[" + d.storage().getClass().getSimpleName() + ","
                + d.palette().getClass().getSimpleName() + ",shared=" + net.sevenstars.middleearth.perf.SharedSlices.isShared(d) + "]";
    }

    private static Object data(PalettedContainer<?> container) {
        try {
            Field field = PalettedContainer.class.getDeclaredField("data");
            field.setAccessible(true);
            return field.get(container);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    // a wrapper over a loaded chunk keeps no column of its own: its section array holds the wrapped chunk's sections,
    // and a write through the wrapper lands in the real chunk
    @GameTest
    public void wrapperSharesSections(TestContext context) throws ReflectiveOperationException {
        ServerWorld world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(1, 1, 1));
        WorldChunk chunk = world.getWorldChunk(at);
        WrapperProtoChunk wrapper = new WrapperProtoChunk(chunk, true);
        Field field = net.minecraft.world.chunk.Chunk.class.getDeclaredField("sectionArray");
        field.setAccessible(true);
        ChunkSection[] own = (ChunkSection[]) field.get(wrapper);
        ChunkSection[] real = chunk.getSectionArray();
        context.assertTrue(own.length == real.length, "wrapper section count differs from its chunk");
        for (int i = 0; i < own.length; i++) {
            context.assertTrue(own[i] == real[i], "wrapper section " + i + " is not the wrapped chunk's section");
        }
        wrapper.setBlockState(at, Blocks.GOLD_BLOCK.getDefaultState(), 0);
        context.assertTrue(world.getBlockState(at).isOf(Blocks.GOLD_BLOCK), "a write through the wrapper missed the chunk");
        context.complete();
    }
}

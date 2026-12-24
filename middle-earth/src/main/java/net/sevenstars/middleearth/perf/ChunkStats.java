package net.sevenstars.middleearth.perf;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.world.ChunkHolder;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.mixin.perf.ServerChunkLoadingManagerAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Measurement only, off unless -Dmiddleearth.chunkStats=true: once a minute, logs each world's loaded chunks split into
 * those a player ticks and those only held for view distance, with the block storage each group holds. Sizes how much
 * packing the untouched outer chunks in memory could save before building it.
 */
public final class ChunkStats {
    private static final Logger LOG = LoggerFactory.getLogger("middle-earth/chunk-stats");

    private ChunkStats() {
    }

    public static void register() {
        if (!Boolean.getBoolean("middleearth.chunkStats")) return;
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getTime() % 1200 == 0) log(world);
        });
    }

    private static void log(ServerWorld world) {
        ServerChunkLoadingManagerAccessor manager = (ServerChunkLoadingManagerAccessor) world.getChunkManager().chunkLoadingManager;
        long[] chunks = new long[2], bytes = new long[2], uniform = new long[2], sections = new long[2];
        for (ChunkHolder holder : manager.middleearth$getChunkHolders().values()) {
            WorldChunk chunk = holder.getWorldChunk();
            if (chunk == null) continue;
            int k = manager.middleearth$isAnyPlayerTicking(chunk.getPos()) ? 0 : 1;
            chunks[k]++;
            for (ChunkSection section : chunk.getSectionArray()) {
                sections[k]++;
                int bits = section.getBlockStateContainer().getElementBits();
                if (bits == 0) uniform[k]++;
                else bytes[k] += 4096L * bits / 8;
            }
        }
        LOG.info("{}: ticked {} chunks ({} sections, {} uniform, {} MB blocks); view-only {} chunks ({} sections, {} uniform, {} MB blocks)",
                world.getRegistryKey().getValue(), chunks[0], sections[0], uniform[0], bytes[0] >> 20,
                chunks[1], sections[1], uniform[1], bytes[1] >> 20);
    }
}

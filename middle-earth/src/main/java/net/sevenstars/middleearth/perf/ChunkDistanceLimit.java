package net.sevenstars.middleearth.perf;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;

/** Duck interfaces for the player-distance cap, see NearbyChunkTicketUpdaterMixin. */
public interface ChunkDistanceLimit {
    // distances past this are not spread
    int middleearth$limit();

    interface Spreader {
        void middleearth$spread(long chunkPos, int level);
    }

    interface Distances {
        Long2ByteMap middleearth$distances();
    }
}

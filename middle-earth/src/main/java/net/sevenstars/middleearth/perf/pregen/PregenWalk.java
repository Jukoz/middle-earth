package net.sevenstars.middleearth.perf.pregen;

import net.minecraft.util.math.ChunkPos;

import java.util.List;

/**
 * The order pre-generation visits chunks in: zone by zone, each from its centre outwards in square rings, keeping the
 * chunks inside its circle and leaving out any an earlier zone already covers. The position is three numbers (zone,
 * ring, step), so it can be saved and resumed exactly.
 *
 * Ring d (d > 0) has 8d chunks, walked along its four sides in turn, starting at the north-west corner:
 * north side west to east, east side north to south, south side east to west, west side south to north.
 */
public final class PregenWalk {
    /** Returned by next() once every zone is walked. */
    public static final long END = Long.MIN_VALUE;

    private final List<PregenZones.Zone> zones;
    private int zone, ring, step;

    public PregenWalk(List<PregenZones.Zone> zones, int zone, int ring, int step) {
        this.zones = zones;
        this.zone = zone;
        this.ring = ring;
        this.step = step;
    }

    public int zone() {
        return zone;
    }

    public int ring() {
        return ring;
    }

    public int step() {
        return step;
    }

    /** The next chunk to visit (a packed ChunkPos), or END. */
    public long next() {
        while (zone < zones.size()) {
            PregenZones.Zone z = zones.get(zone);
            while (ring <= z.radius()) {
                int count = ring == 0 ? 1 : 8 * ring;
                while (step < count) {
                    int dx, dz;
                    if (ring == 0) {
                        dx = 0;
                        dz = 0;
                    } else {
                        int side = step / (2 * ring), t = step % (2 * ring);
                        switch (side) {
                            case 0 -> { dx = -ring + t; dz = -ring; }
                            case 1 -> { dx = ring; dz = -ring + t; }
                            case 2 -> { dx = ring - t; dz = ring; }
                            default -> { dx = -ring; dz = ring - t; }
                        }
                    }
                    step++;
                    int x = z.chunkX() + dx, cz = z.chunkZ() + dz;
                    if (z.contains(x, cz) && !coveredEarlier(x, cz)) return ChunkPos.toLong(x, cz);
                }
                ring++;
                step = 0;
            }
            zone++;
            ring = 0;
            step = 0;
        }
        return END;
    }

    private boolean coveredEarlier(int x, int z) {
        for (int i = 0; i < zone; i++) if (zones.get(i).contains(x, z)) return true;
        return false;
    }

    /** How many chunks the whole walk visits, counted from the start. */
    public static long count(List<PregenZones.Zone> zones) {
        PregenWalk walk = new PregenWalk(zones, 0, 0, 0);
        long n = 0;
        while (walk.next() != END) n++;
        return n;
    }
}

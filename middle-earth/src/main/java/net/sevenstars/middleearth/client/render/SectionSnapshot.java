package net.sevenstars.middleearth.client.render;

import net.minecraft.block.BlockState;

import java.util.Arrays;

/**
 * A builder thread's read cache for the section it is meshing: block states and light levels of the section plus its
 * one-block rim (see SectionSnapshotMixin). Owned by the thread rather than the region, so queued regions carry none.
 */
public final class SectionSnapshot {
    public static final int SIDE = 18;
    public static final int VOLUME = SIDE * SIDE * SIDE;

    private static final ThreadLocal<SectionSnapshot> CURRENT = ThreadLocal.withInitial(SectionSnapshot::new);

    public final BlockState[] states = new BlockState[VOLUME];
    /** light level + 1, so 0 means not read yet */
    public final byte[] sky = new byte[VOLUME];
    public final byte[] block = new byte[VOLUME];
    private Object owner;

    private SectionSnapshot() {
    }

    /** This thread's cache for the given region, wiped first if it last held another one. */
    public static SectionSnapshot of(Object region) {
        SectionSnapshot snapshot = CURRENT.get();
        if (snapshot.owner != region) {
            Arrays.fill(snapshot.states, null);
            Arrays.fill(snapshot.sky, (byte) 0);
            Arrays.fill(snapshot.block, (byte) 0);
            snapshot.owner = region;
        }
        return snapshot;
    }
}

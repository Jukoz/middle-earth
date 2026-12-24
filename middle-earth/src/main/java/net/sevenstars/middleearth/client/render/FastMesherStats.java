package net.sevenstars.middleearth.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

/** Running counts for the fast mesher, kept apart from it so the debug screen never loads Indigo's classes. */
@Environment(EnvType.CLIENT)
public final class FastMesherStats {
    static final LongAdder FAST = new LongAdder();
    static final LongAdder CANDIDATES = new LongAdder();
    static final AtomicInteger REJECTED_MODELS = new AtomicInteger();

    private FastMesherStats() {
    }

    /** Debug-screen line, or null before any candidate block was meshed. */
    public static String line() {
        long all = CANDIDATES.sum();
        if (all == 0) return null;
        return "ME fast meshing: " + FAST.sum() * 100 / all + "% of plain-model blocks, " + REJECTED_MODELS.get() + " models left to Indigo";
    }
}

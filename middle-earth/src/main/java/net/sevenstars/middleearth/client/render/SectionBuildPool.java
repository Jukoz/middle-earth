package net.sevenstars.middleearth.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.thread.NameableExecutor;

import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** The client's own pool for section meshing and the visibility graph: half the cores, a touch above normal priority. */
@Environment(EnvType.CLIENT)
public final class SectionBuildPool {
    private static NameableExecutor pool;

    private SectionBuildPool() {
    }

    /** Builder threads the pool runs: the setting, or half the cores. */
    public static int threads() {
        int set = net.sevenstars.middleearth.client.settings.MeOptions.sectionBuilderThreads();
        return set > 0 ? set : Math.max(2, Runtime.getRuntime().availableProcessors() / 2);
    }

    public static synchronized NameableExecutor get() {
        if (pool == null) {
            int threads = threads();
            AtomicInteger n = new AtomicInteger();
            pool = new NameableExecutor(net.sevenstars.middleearth.perf.cpu.CoreBudget.meshPool(Executors.newFixedThreadPool(threads, r -> {
                Thread t = new Thread(r, "ME Section Builder #" + n.incrementAndGet());
                t.setDaemon(true);
                t.setPriority(Thread.NORM_PRIORITY + 1);
                return t;
            })));
        }
        return pool;
    }
}

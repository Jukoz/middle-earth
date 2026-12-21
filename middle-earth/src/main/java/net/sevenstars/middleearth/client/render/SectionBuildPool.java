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

    public static synchronized NameableExecutor get() {
        if (pool == null) {
            int set = net.sevenstars.middleearth.client.settings.MeOptions.sectionBuilderThreads();
            int threads = set > 0 ? set : Math.max(2, Runtime.getRuntime().availableProcessors() / 2);
            AtomicInteger n = new AtomicInteger();
            pool = new NameableExecutor(Executors.newFixedThreadPool(threads, r -> {
                Thread t = new Thread(r, "ME Section Builder #" + n.incrementAndGet());
                t.setDaemon(true);
                t.setPriority(Thread.NORM_PRIORITY + 1);
                return t;
            }));
        }
        return pool;
    }
}

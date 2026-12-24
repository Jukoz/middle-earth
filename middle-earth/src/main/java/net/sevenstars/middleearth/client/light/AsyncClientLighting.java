package net.sevenstars.middleearth.client.light;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.LightType;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.ChunkProvider;
import net.minecraft.world.chunk.light.LightSourceView;
import net.minecraft.world.chunk.light.LightingProvider;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.LockSupport;

/**
 * The client's light engine, run on its own thread instead of the render thread. Changes asked for elsewhere are
 * queued and applied there in order, once per frame. Reads already go to the published snapshot, which only this
 * thread replaces. Light-change callbacks and "column lit" news go back to the render thread, so meshes still wait
 * for a chunk's light as before. -Dmiddleearth.asyncClientLight=false keeps vanilla's render-thread lighting.
 */
public final class AsyncClientLighting extends LightingProvider {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("middle-earth");
    private static final Thread WORKER = new Thread(AsyncClientLighting::run, "ME Client Light");
    private static volatile @Nullable AsyncClientLighting current;

    static {
        WORKER.setDaemon(true);
        WORKER.setPriority(Thread.NORM_PRIORITY - 1);
    }

    // changes asked for on other threads, in order; two buffers swapped each run so neither side allocates per call
    private static final int CHECK = 0, STATUS = 1, COLUMN = 2, PROPAGATE = 3, DATA = 4, RETAIN = 5, FLAG = 8;
    private final Object lock = new Object();
    private Ops pending = new Ops(), draining = new Ops();
    // render-thread only: columns turned off since the last frame
    private final LongOpenHashSet unlit = new LongOpenHashSet();
    private final ConcurrentLinkedQueue<Runnable> toRender = new ConcurrentLinkedQueue<>();
    // light-thread only: columns enabled since the last publish
    private final LongArrayList newlyEnabled = new LongArrayList();
    // render-thread only: columns the render thread wants lit
    private final LongOpenHashSet requested = new LongOpenHashSet();
    // columns whose light is published; copied on change so any thread can read it
    private volatile LongOpenHashSet lit = new LongOpenHashSet();
    // light-thread only
    private final ColouredLight colour;
    // the camera's chunk column, set by the render thread each frame
    private volatile long camera = ChunkPos.ORIGIN.toLong();

    public AsyncClientLighting(ChunkProvider chunks, boolean blockLight, boolean skyLight) {
        this(new Callbacks(chunks), blockLight, skyLight);
    }

    private AsyncClientLighting(Callbacks callbacks, boolean blockLight, boolean skyLight) {
        super(callbacks, blockLight, skyLight);
        callbacks.owner = this;
        colour = new ColouredLight(this, callbacks.chunks);
        // the thread starts with the first engine, so it never runs when another light mod has the client
        synchronized (WORKER) {
            if (WORKER.getState() == Thread.State.NEW) WORKER.start();
        }
        current = this;
        LightBrickAtlas.reset();
        // drop bricks still queued from the last world and build this one's from scratch
        LightBricks.requestAll();
        MeLightPath.recheck();
    }

    /** Whether the client world's light runs here (it doesn't when another light-engine mod is installed). */
    public static boolean inUse() {
        return current != null;
    }

    /** Whether this engine still belongs to the client's world; an old world's last run must not publish. */
    static boolean isCurrent(LightingProvider lighting) {
        return current == lighting;
    }

    /** Lets go of the engine when the player leaves a world. */
    public static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            AsyncClientLighting leaving = current;
            if (leaving != null) client.execute(() -> leaving.release());
        });
    }

    /** Leaving the world: lets the old world go and stands the light path down until the next one. */
    private void release() {
        // a new world may already have replaced this engine
        if (current != this) return;
        current = null;
        LightBricks.requestAll();
        LightBrickAtlas.reset();
        MeLightPath.recheck();
    }

    private static boolean onWorker() {
        return Thread.currentThread() == WORKER;
    }

    private static void run() {
        while (true) {
            AsyncClientLighting lighting = current;
            if (lighting != null) {
                try {
                    lighting.work();
                } catch (Throwable t) {
                    LOGGER.error("Client light update failed", t);
                }
            }
            LockSupport.park();
        }
    }

    private void work() {
        long start = System.nanoTime();
        Ops ops;
        synchronized (lock) {
            ops = pending;
            pending = draining;
            draining = ops;
        }
        int count = ops.size;
        try {
            for (int i = 0; i < count; i++) {
                try {
                    apply(ops.op[i], ops.arg[i], ops.obj[i]);
                } catch (RuntimeException e) {
                    LOGGER.error("Client light change failed", e);
                }
            }
        } finally {
            // the buffer comes back as the next pending one, so it must always be emptied
            Arrays.fill(ops.obj, 0, count, null);
            ops.size = 0;
        }
        super.doLightUpdates();
        // chunks can mesh as soon as vanilla light is in; colour follows
        if (!newlyEnabled.isEmpty()) {
            long[] columns = newlyEnabled.toLongArray();
            newlyEnabled.clear();
            toRender.add(() -> markLit(columns));
        }
        long vanillaDone = System.nanoTime();
        colour.update(camera);
        LightStats.lightRun(vanillaDone - start, System.nanoTime() - vanillaDone, count);
    }

    // vanilla asks the section graph to look at a chunk right after its light arrives; here the light lands a frame or
    // more later, so the graph has already passed it by and has to be asked again
    private void markLit(long[] columns) {
        LongOpenHashSet next = lit.clone();
        for (long column : columns) if (requested.contains(column)) next.add(column);
        lit = next;
        WorldRenderer renderer = MinecraftClient.getInstance().worldRenderer;
        for (long column : columns) if (next.contains(column)) renderer.scheduleNeighborUpdates(new ChunkPos(column));
    }

    private void queue(int op, long arg, @Nullable Object obj) {
        synchronized (lock) {
            pending.add((byte) op, arg, obj);
        }
    }

    private void apply(byte op, long a, @Nullable Object obj) {
        boolean flag = (op & FLAG) != 0;
        switch (op & 7) {
            case CHECK -> {
                super.checkBlock(BlockPos.fromLong(a));
                colour.blockChanged(BlockPos.unpackLongX(a), BlockPos.unpackLongY(a), BlockPos.unpackLongZ(a));
            }
            case STATUS -> super.setSectionStatus(ChunkSectionPos.from(a), flag);
            case COLUMN -> {
                ChunkPos pos = new ChunkPos(a);
                super.setColumnEnabled(pos, flag);
                colour.columnEnabled(pos, flag);
                if (flag) newlyEnabled.add(a);
            }
            case PROPAGATE -> super.propagateLight(new ChunkPos(a));
            case DATA -> super.enqueueSectionData(flag ? LightType.SKY : LightType.BLOCK, ChunkSectionPos.from(a), (ChunkNibbleArray) obj);
            default -> super.setRetainData(new ChunkPos(a), flag);
        }
    }

    // the render thread's once-a-frame light call: hand back finished work, then wake the light thread
    @Override
    public int doLightUpdates() {
        if (onWorker()) return super.doLightUpdates();
        Runnable done;
        while ((done = toRender.poll()) != null) done.run();
        if (!unlit.isEmpty()) {
            LongOpenHashSet next = lit.clone();
            for (LongIterator it = unlit.iterator(); it.hasNext(); ) {
                long column = it.nextLong();
                if (!requested.contains(column)) next.remove(column);
            }
            unlit.clear();
            lit = next;
        }
        BlockPos eye = MinecraftClient.getInstance().gameRenderer.getCamera().getBlockPos();
        camera = ChunkPos.toLong(eye.getX() >> 4, eye.getZ() >> 4);
        LightBrickAtlas.frame(camera);
        LightStats.frame();
        LockSupport.unpark(WORKER);
        return 0;
    }

    @Override
    public boolean hasUpdates() {
        if (onWorker()) return super.hasUpdates();
        synchronized (lock) {
            return pending.size > 0;
        }
    }

    @Override
    public void checkBlock(BlockPos pos) {
        if (onWorker()) super.checkBlock(pos);
        else queue(CHECK, pos.asLong(), null);
    }

    @Override
    public void setSectionStatus(ChunkSectionPos pos, boolean notReady) {
        if (onWorker()) super.setSectionStatus(pos, notReady);
        else queue(STATUS | (notReady ? FLAG : 0), pos.asLong(), null);
    }

    @Override
    public void setColumnEnabled(ChunkPos pos, boolean enabled) {
        if (onWorker()) {
            super.setColumnEnabled(pos, enabled);
            return;
        }
        long column = pos.toLong();
        if (enabled) {
            requested.add(column);
        } else {
            requested.remove(column);
            // taken out of the published set once a frame, not copied per column
            if (lit.contains(column)) unlit.add(column);
        }
        queue(COLUMN | (enabled ? FLAG : 0), column, null);
    }

    @Override
    public void propagateLight(ChunkPos pos) {
        if (onWorker()) super.propagateLight(pos);
        else queue(PROPAGATE, pos.toLong(), null);
    }

    @Override
    public void enqueueSectionData(LightType type, ChunkSectionPos pos, @Nullable ChunkNibbleArray nibbles) {
        if (onWorker()) super.enqueueSectionData(type, pos, nibbles);
        else queue(DATA | (type == LightType.SKY ? FLAG : 0), pos.asLong(), nibbles);
    }

    @Override
    public void setRetainData(ChunkPos pos, boolean retainData) {
        if (onWorker()) super.setRetainData(pos, retainData);
        else queue(RETAIN | (retainData ? FLAG : 0), pos.toLong(), null);
    }

    @Override
    public boolean isLightingEnabled(long sectionPos) {
        if (onWorker()) return super.isLightingEnabled(sectionPos);
        return lit.contains(ChunkPos.toLong(ChunkSectionPos.unpackX(sectionPos), ChunkSectionPos.unpackZ(sectionPos)));
    }

    private static final class Ops {
        byte[] op = new byte[1024];
        long[] arg = new long[1024];
        Object[] obj = new Object[1024];
        int size;

        void add(byte o, long a, @Nullable Object x) {
            if (size == op.length) {
                op = Arrays.copyOf(op, size * 2);
                arg = Arrays.copyOf(arg, size * 2);
                obj = Arrays.copyOf(obj, size * 2);
            }
            op[size] = o;
            arg[size] = a;
            obj[size] = x;
            size++;
        }
    }

    // light-change news is raised on the light thread but schedules mesh rebuilds, so it goes to the render thread
    private static final class Callbacks implements ChunkProvider {
        private final ChunkProvider chunks;
        private AsyncClientLighting owner;

        Callbacks(ChunkProvider chunks) {
            this.chunks = chunks;
        }

        @Override
        public @Nullable LightSourceView getChunk(int x, int z) {
            return chunks.getChunk(x, z);
        }

        @Override
        public BlockView getWorld() {
            return chunks.getWorld();
        }

        @Override
        public void onLightUpdate(LightType type, ChunkSectionPos pos) {
            if (onWorker()) {
                (type == LightType.BLOCK ? owner.colour.blockChanged : owner.colour.skyChanged).add(pos.asLong());
                owner.toRender.add(() -> chunks.onLightUpdate(type, pos));
            } else {
                chunks.onLightUpdate(type, pos);
            }
        }
    }
}

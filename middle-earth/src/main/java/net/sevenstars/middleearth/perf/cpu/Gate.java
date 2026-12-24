package net.sevenstars.middleearth.perf.cpu;

/**
 * A permit gate for a pool the core budget controls: a job takes a permit before it starts and gives it back when it
 * ends, and waits (parked, using no CPU) while every permit is taken. The budget changes the number of permits as it
 * goes; a job already running is never stopped. With no limit set (watch mode, or the budget off) a job never waits.
 * <p>
 * A pool can also be wrapped whole ({@link #wrap}): each task then takes its permit on the pool's thread just before it
 * runs, so a pool with more threads than permits parks the extra threads.
 * <p>
 * A gated job must never wait on another gated job: the chunk savers, the cold packer and the client pools don't.
 */
public final class Gate {
    private int limit = Integer.MAX_VALUE;
    private int running, waiters;
    // tasks handed to a wrapped pool that haven't reached their permit yet
    private final java.util.concurrent.atomic.AtomicInteger queued = new java.util.concurrent.atomic.AtomicInteger();

    /** Takes a permit, waiting for one if needed. */
    public synchronized void acquire() {
        if (running >= limit) {
            waiters++;
            try {
                while (running >= limit) wait(100);
            } catch (InterruptedException e) {
                // an interrupted job (a pool shutting down) runs anyway, briefly over the limit, rather than being dropped
                Thread.currentThread().interrupt();
            } finally {
                waiters--;
            }
        }
        running++;
    }

    public synchronized void release() {
        running--;
        notifyAll();
    }

    /** Runs job holding a permit. */
    public <T> T run(java.util.function.Supplier<T> job) {
        acquire();
        try {
            return job.get();
        } finally {
            release();
        }
    }

    /** The number of jobs that may run at once (0 holds every new job back); Integer.MAX_VALUE for no limit. */
    public synchronized void limit(int permits) {
        if (permits == limit) return;
        limit = Math.max(0, permits);
        notifyAll();
    }

    public synchronized int running() {
        return running;
    }

    /** Jobs waiting for a permit, counting tasks still queued in a wrapped pool. */
    public synchronized int waiting() {
        return waiters + queued.get();
    }

    /** The pool with every task it runs held to this gate's permits; shutting it down shuts the pool down. */
    public java.util.concurrent.ExecutorService wrap(java.util.concurrent.ExecutorService pool) {
        return new Gated(pool, task -> true);
    }

    /** As {@link #wrap(java.util.concurrent.ExecutorService)}, but only tasks that held accepts wait; the rest run at once. */
    public java.util.concurrent.ExecutorService wrap(java.util.concurrent.ExecutorService pool, java.util.function.Predicate<Runnable> held) {
        return new Gated(pool, held);
    }

    private final class Gated extends java.util.concurrent.AbstractExecutorService {
        private final java.util.concurrent.ExecutorService pool;
        private final java.util.function.Predicate<Runnable> held;

        Gated(java.util.concurrent.ExecutorService pool, java.util.function.Predicate<Runnable> held) {
            this.pool = pool;
            this.held = held;
        }

        @Override
        public void execute(Runnable task) {
            if (!held.test(task)) {
                pool.execute(task);
                return;
            }
            queued.incrementAndGet();
            try {
                pool.execute(() -> {
                    queued.decrementAndGet();
                    acquire();
                    try {
                        task.run();
                    } finally {
                        release();
                    }
                });
            } catch (RuntimeException e) {
                queued.decrementAndGet();
                throw e;
            }
        }

        @Override
        public void shutdown() {
            pool.shutdown();
        }

        @Override
        public java.util.List<Runnable> shutdownNow() {
            java.util.List<Runnable> left = pool.shutdownNow();
            queued.addAndGet(-left.size());
            return left;
        }

        @Override
        public boolean isShutdown() {
            return pool.isShutdown();
        }

        @Override
        public boolean isTerminated() {
            return pool.isTerminated();
        }

        @Override
        public boolean awaitTermination(long timeout, java.util.concurrent.TimeUnit unit) throws InterruptedException {
            return pool.awaitTermination(timeout, unit);
        }
    }
}

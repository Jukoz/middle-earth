package net.sevenstars.middleearth.client.render;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A step that may be sent to an executor more than once but runs once. A send can throw after the step is already
 * queued, so a step whose send failed is kept and sent again; whichever copy runs first does the work.
 */
public final class RunOnce implements Runnable {
    private final AtomicBoolean claimed = new AtomicBoolean();
    private final Runnable action;

    public RunOnce(Runnable action) {
        this.action = action;
    }

    @Override
    public void run() {
        if (claimed.compareAndSet(false, true)) action.run();
    }
}

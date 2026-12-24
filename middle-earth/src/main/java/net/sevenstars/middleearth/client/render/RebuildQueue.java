package net.sevenstars.middleearth.client.render;

/** The chunk builder's side of RebuildBudget (RebuildQueueMixin). */
public interface RebuildQueue {
    /**
     * Once a frame on the render thread: hands back buffers a failed build couldn't, restarts a stalled build chain,
     * and with sweep set drops cancelled tasks and those for sections unseen since staleBefore.
     * Returns how many builds are queued or running.
     */
    int middleearth$frame(int staleBefore, boolean sweep);
}

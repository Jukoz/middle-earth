package net.sevenstars.middleearth.client.settings;

import jdk.jfr.Category;
import jdk.jfr.Description;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

/** One client frame, for Flight Recorder captures: the frame time, what the Target FPS governor was doing,
 * and where the frame was drawn (FrameContext), so separate play sessions can be compared in like situations. */
@Name("middleearth.Frame")
@Label("Middle-earth Frame")
@Category({"Middle-earth", "Client"})
@Description("Time between the starts of two client frames")
@StackTrace(false)
public class FrameEvent extends jdk.jfr.Event {
    @Label("Frame (ns)")
    public long frameNs;
    @Label("Target FPS")
    public int target;
    @Label("Governor Step")
    public int step;
    @Label("Biome")
    public String biome;
    @Label("Render Distance")
    public int renderDistance;
    @Label("Entities Loaded")
    public int entities;
    @Label("Motion (0 still, 1 walking, 2 fast)")
    public byte motion;
    @Label("Height Above Ground")
    public int aboveGround;
    @Label("Sodium")
    public boolean sodium;
}

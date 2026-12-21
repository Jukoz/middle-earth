package net.sevenstars.middleearth.client.settings;

import jdk.jfr.Category;
import jdk.jfr.Description;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

/** One client frame, for Flight Recorder captures: the frame time plus what the Target FPS governor was doing. */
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
}

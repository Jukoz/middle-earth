package net.sevenstars.middleearth.perf.memory;

import jdk.jfr.Category;
import jdk.jfr.DataAmount;
import jdk.jfr.Description;
import jdk.jfr.Label;
import jdk.jfr.Name;

/** A JFR record of each switch between calm and load in the memory governor, to line up against collections. */
@Name("middleearth.MemoryGovernor")
@Label("Middle-earth Memory Governor")
@Category({"Middle-earth", "Performance"})
@Description("Adaptive memory switching between handing spare heap back (calm) and letting it grow (load)")
public class MemoryGovernorEvent extends jdk.jfr.Event {
    @Label("Calm")
    public boolean calm;

    @Label("Live heap")
    @DataAmount
    public long live;

    @Label("Heap held")
    @DataAmount
    public long held;

    @Label("Least heap asked for")
    @DataAmount
    public long floor;
}

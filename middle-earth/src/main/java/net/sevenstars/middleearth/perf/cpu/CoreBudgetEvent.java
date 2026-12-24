package net.sevenstars.middleearth.perf.cpu;

import jdk.jfr.Category;
import jdk.jfr.Description;
import jdk.jfr.Label;
import jdk.jfr.Name;

/** A JFR record of each change in the core budget's permits, to line up against frame and tick records. */
@Name("middleearth.CoreBudget")
@Label("Middle-earth Core Budget")
@Category({"Middle-earth", "Performance"})
@Description("Worker-core permits the core budget would give each kind of work")
public class CoreBudgetEvent extends jdk.jfr.Event {
    @Label("Budget (cores)")
    public int budget;

    @Label("Pressure (permits held back)")
    public int pressure;

    @Label("Permits")
    public String grants;
}

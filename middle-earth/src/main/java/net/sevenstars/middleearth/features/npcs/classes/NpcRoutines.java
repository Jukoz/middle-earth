package net.sevenstars.middleearth.features.npcs.classes;

import net.sevenstars.middleearth.features.npcs.classes.data.RoutineData;
import net.sevenstars.middleearth.features.npcs.classes.data.RoutineData.Period;

public class NpcRoutines {
    // Guards, patrols, scouts and the orcs who work shifts
    public final static RoutineData SHIFTS = new RoutineData(Period.SHIFTS, false);
    // Leaders and hunters. Doesn't run from a fight
    public final static RoutineData DAY = new RoutineData(Period.DAY, false);
    // Gatherers, herders and trades. Runs home from a fight and leaves it to the guards
    public final static RoutineData TIMID_DAY = new RoutineData(Period.DAY, true);
    public final static RoutineData OUTLAW = new RoutineData(Period.ALWAYS, false);
}

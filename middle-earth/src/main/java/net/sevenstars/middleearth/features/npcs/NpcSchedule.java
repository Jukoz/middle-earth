package net.sevenstars.middleearth.features.npcs;

import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeTypes;
import net.minecraft.world.attribute.timeline.Timeline;
import net.minecraft.world.attribute.timeline.TimelineEntry;
import net.minecraft.world.attribute.timeline.TrackEvaluator;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.classes.data.RoutineData.Period;
import net.sevenstars.middleearth.features.npcs.settlement.BedTag.Watch;
import net.sevenstars.middleearth.features.npcs.settlement.Residents;

import java.util.List;
import java.util.Optional;

// The NPC day as tracks of vanilla's timeline: idle, work or rest. The times are data, in timeline/npc_schedule.json.
// They are read through the tracks' own evaluators and not the world's attribute, so that each bed can read its own time
public class NpcSchedule {
    // Blocks round the bed that its resident keeps to when idle. First guess
    public static final int HOME_RADIUS = 32;
    // Blocks round a link, or a bed at rest, that count as being at it
    private static final int STATION_RADIUS = 2;
    // Ticks at one link before the next
    private static final int WORK_SPELL = 600;

    public static final EnvironmentAttribute<Activity> DAY = track("npc_day");
    public static final EnvironmentAttribute<Activity> WATCH = track("npc_watch");
    // Ticks over which a village goes to bed and gets up, each bed keeping its own place in the spread
    private static final int SPREAD = 1500;
    private static final RegistryKey<Timeline> SCHEDULE = RegistryKey.of(RegistryKeys.TIMELINE, MiddleEarth.id("npc_schedule"));

    // Built once at server start, by checkTimeline
    private static TrackEvaluator<Activity> day, watch;
    // Half the schedule's period: the second watch is the first read this much later
    private static int half;

    private static EnvironmentAttribute<Activity> track(String name) {
        return Registry.register(Registries.ENVIRONMENTAL_ATTRIBUTE, MiddleEarth.id("gameplay/" + name),
                EnvironmentAttribute.builder(EnvironmentAttributeTypes.ACTIVITY).defaultValue(Activity.IDLE).build());
    }

    // Reads the timeline's tracks into evaluators. Refuses one that lacks what the schedule reads, naming it, so that bad data fails at load and not in a resident's tick
    public static void checkTimeline(Registry<Timeline> timelines) {
        Timeline timeline = timelines.getValueOrThrow(SCHEDULE);
        TrackEvaluator<Activity> newDay = evaluator(timeline, DAY);
        TrackEvaluator<Activity> newWatch = evaluator(timeline, WATCH);
        half = period(timeline) / 2;
        day = newDay;
        watch = newWatch;
    }

    private static int period(Timeline timeline) {
        return timeline.getPeriod().orElseThrow(() -> new IllegalStateException("Timeline " + SCHEDULE.getValue() + " has no period_ticks"));
    }

    @SuppressWarnings("unchecked")
    private static TrackEvaluator<Activity> evaluator(Timeline timeline, EnvironmentAttribute<Activity> attribute) {
        TimelineEntry<Activity, Activity> entry = (TimelineEntry<Activity, Activity>) timeline.tracks.get(attribute);
        if(entry == null)
            throw new IllegalStateException("Timeline " + SCHEDULE.getValue() + " has no track for " + attribute);
        // The track's interpolator as vanilla's own read passes it
        return entry.argumentTrack().createEvaluator(timeline.getPeriod(), entry.modifier().argumentKeyframeLerp(attribute));
    }

    // How far into the spread this bed sits, the same every night and after a reload
    private static int offset(BlockPos head) {
        return Math.floorMod(MathHelper.hashCode(head), SPREAD);
    }

    // What the npc's track says at its bed, empty when it has none. With no period (an outlaw) it is idle there.
    // A day resident is late by its bed's offset all day: it rises, works and sleeps in its own place in the village's spread.
    // One that shuns the sun keeps night hours, the day track half a period late, whatever its period
    public static Optional<Activity> activity(NpcEntity npc) {
        Optional<BlockPos> bed = npc.household().bed();
        if(bed.isEmpty() || npc.getIdentity().isEmpty())
            return Optional.empty();
        NpcIdentity identity = npc.getIdentity().get();
        Period period = identity.routine().period();
        boolean night = identity.npcClass().value().shunsSun();
        if(period == Period.ALWAYS && !night)
            return Optional.of(Activity.IDLE);
        BlockPos head = bed.get();
        World world = npc.getEntityWorld();
        long time = world.getTimeOfDay();
        if(night)
            return Optional.of(day.get(time + half - offset(head)));
        if(period == Period.DAY)
            return Optional.of(day.get(time - offset(head)));
        // The second watch is the first read half a period later; one with no watch keeps the first. It comes on duty on the hour and goes off late by its bed's offset, so one watch is always on
        long shifted = time + (npc.household().watch().orElse(Watch.FIRST) == Watch.SECOND ? half : 0);
        return Optional.of(watch.get(shifted) == Activity.WORK || watch.get(shifted - offset(head)) == Activity.WORK ? Activity.WORK : Activity.REST);
    }

    // The link it should be at now: at work, not fighting, with links. Each bed turns to the next link at its own place in the spread
    public static Optional<BlockPos> link(NpcEntity npc) {
        List<BlockPos> links = npc.household().links();
        if(links.isEmpty() || npc.getTarget() != null || !activity(npc).equals(Optional.of(Activity.WORK)))
            return Optional.empty();
        long turn = Math.floorMod(npc.getEntityWorld().getTime() + offset(npc.household().bed().get()), (long) WORK_SPELL * links.size());
        return Optional.of(links.get((int) (turn / WORK_SPELL)));
    }

    // Work is at a link, the links in turn; anything else is at the bed. In a fight the point it fought from stays, the centre of the ring its chase is held to
    public static void setHome(NpcEntity npc) {
        Optional<Activity> activity = activity(npc);
        if(activity.isEmpty()) {
            // Not a resident: a wild NPC loiters round where it was born or left. An egg or a summon keeps the home it was given
            if(npc.isWild())
                npc.setPositionTarget(npc.wildHome(), HOME_RADIUS);
            return;
        }
        BlockPos home = npc.household().bed().get();
        int radius = HOME_RADIUS;
        Optional<BlockPos> link = link(npc);
        // A bed that is broken or replaced is not gone to: at rest it wanders round where it was, as it does when idle
        if(link.isPresent()) {
            home = link.get();
            radius = STATION_RADIUS;
        } else if(npc.getIdentity().get().routine().confined() || activity.get() == Activity.REST && Residents.tagged(npc.getEntityWorld(), home))
            radius = STATION_RADIUS;
        npc.setPositionTarget(home, radius);
    }
}

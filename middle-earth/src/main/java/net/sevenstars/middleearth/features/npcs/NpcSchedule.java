package net.sevenstars.middleearth.features.npcs;

import net.minecraft.entity.LivingEntity;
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
import net.sevenstars.middleearth.features.npcs.NpcEntity.Stance;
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
    // Blocks round its home point in which a fighter takes on an enemy in view. At a post, where it stands in its own range, a smaller ring
    private static final int SIGHT_RADIUS = 32;
    private static final int POST_SIGHT_RADIUS = 16;
    // Blocks from its home point that a fighter follows an enemy to, then gives up and walks home
    private static final int CHASE_RADIUS = 64;
    // Blocks from a fighter within which an enemy is fought wherever the fighter stands
    private static final int DEFENCE = 4;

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

    // Work is at a link, the links in turn; anything else is round the bed, close to it at rest or idle in the rain. In a fight the point it fought from stays, the centre of the ring its chase is held to
    public static void setHome(NpcEntity npc) {
        if(npc.getTarget() != null) {
            // A commoner that flees hops to spots round itself, which an anchor would corner. A fighter keeps the point it fought from; one with no home has the point it was born or left at, or none
            BlockPos home = null;
            if(npc.stance() == Stance.FIGHT)
                home = !npc.isResident() ? npc.wildHome() : npc.hasPositionTarget() ? npc.getPositionTarget() : npc.household().bed().get();
            if(home == null)
                npc.clearPositionTarget();
            else
                npc.setPositionTarget(home, CHASE_RADIUS);
            return;
        }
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
        boolean staysIn = activity.get() == Activity.REST || activity.get() == Activity.IDLE && npc.getEntityWorld().isRaining();
        // A bed that is broken or replaced is not gone to: it wanders round where it was
        if(link.isPresent()) {
            home = link.get();
            radius = STATION_RADIUS;
        } else if(npc.getIdentity().get().routine().confined() || staysIn && Residents.tagged(npc.getEntityWorld(), home))
            radius = STATION_RADIUS;
        npc.setPositionTarget(home, radius);
    }

    // Inside the ring round its home point, or with none
    private static boolean inRing(NpcEntity npc, BlockPos pos, int radius) {
        return !npc.hasPositionTarget() || npc.getPositionTarget().isWithinDistance(pos, radius);
    }

    // Holding one of its links: the ring round a bed at rest is as wide as a link's, so the radius alone does not say
    private static boolean atLink(NpcEntity npc) {
        return npc.getPositionTargetRange() == STATION_RADIUS && npc.household().links().contains(npc.getPositionTarget());
    }

    // An enemy a fighter may take on sight: in view inside the ring round its home point
    public static boolean inSight(NpcEntity npc, LivingEntity target) {
        return inRing(npc, target.getBlockPos(), atLink(npc) ? POST_SIGHT_RADIUS : SIGHT_RADIUS);
    }

    // An enemy it may take or keep: a commoner's threat is about itself, and a fighter fights on while it is inside its chase ring, or the enemy is at its heels
    public static boolean withinReach(NpcEntity npc, LivingEntity target) {
        return inRing(npc, npc.getBlockPos(), CHASE_RADIUS) || !npc.isFighter() || npc.squaredDistanceTo(target) <= DEFENCE * DEFENCE;
    }
}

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
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import net.sevenstars.middleearth.features.npcs.settlement.BedTag.Watch;
import net.sevenstars.middleearth.features.npcs.settlement.Residents;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

// The NPC day as tracks of vanilla's timeline: idle, work or rest, with the times in timeline/npc_schedule.json
// Read through the tracks' own evaluators and not the world's attribute, so that each bed can read its own time
public class NpcSchedule {
    // Blocks round the bed that its resident keeps to when idle
    public static final int HOME_RADIUS = 32;
    // Blocks round a link, or a bed at rest, that count as being at it
    private static final int STATION_RADIUS = 2;
    // Blocks round a link for one who finds somebody standing at it: the room before a station can be a single cell
    private static final int SHARED_RADIUS = 3;
    // Blocks round a stop on a guard's rounds, which can be somebody's station or behind the bars of a cell
    private static final int ROUND_RADIUS = 5;
    private static final double BESIDE = 1.5;
    // Ticks at one link before the next
    private static final int WORK_SPELL = 600;
    // Blocks round its home point in which a fighter takes on an enemy in view, larger on guard. Less than the chase, or it would take back the one it gave up
    private static final int SIGHT_RADIUS = 32;
    public static final int GUARD_SIGHT_RADIUS = 48;
    // Blocks from its home point, or the middle of its site, that a fighter follows an enemy to, then gives up and walks home
    public static final int CHASE_RADIUS = 64;
    // Blocks a call for help carries, and that a helper comes: across a village
    public static final int CALL_RADIUS = 2 * CHASE_RADIUS;
    // Blocks from a fighter within which an enemy is fought wherever the fighter stands
    private static final int DEFENCE = 4;

    public static final EnvironmentAttribute<Activity> DAY = track("npc_day");
    public static final EnvironmentAttribute<Activity> WATCH = track("npc_watch");
    // Ticks over which a village goes to bed and gets up, each bed keeping its own place in the spread
    private static final int SPREAD = 1500;
    // One guard in this many of those that shun the sun looks out by day
    private static final int LOOKOUTS = 3;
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

    // What the npc's track says at its bed, null when it has none. An outlaw is idle there
    // A day resident is late by its bed's offset, so each rises, works and sleeps in its own place in the spread
    // One that shuns the sun keeps night hours, the day track half a period late, but for the lookouts
    public static @Nullable Activity activity(NpcEntity npc) {
        Optional<BlockPos> bed = npc.household().bed();
        if(bed.isEmpty())
            return null;
        NpcIdentity identity = npc.identity();
        BlockPos head = bed.get();
        long time = npc.getEntityWorld().getTimeOfDay();
        if(identity.npcClass().value().shunsSun())
            return day.get(time + (npc.isGuard() && offset(head) % LOOKOUTS == 0 ? 0 : half) - offset(head));
        return switch(identity.routine()) {
            case OUTLAW -> Activity.IDLE;
            case DAY, TIMID_DAY -> day.get(time - offset(head));
            case SHIFTS -> {
                // The second watch is the first half a period later. A watch comes on duty on the hour and goes off late by its bed's offset, so one is always on
                long shifted = time + (npc.household().watch().orElse(Watch.FIRST) == Watch.SECOND ? half : 0);
                yield watch.get(shifted) == Activity.WORK ? Activity.WORK : watch.get(shifted - offset(head));
            }
        };
    }

    // In hiding, or out of the rain unless it is on guard or works at its stations. Wading is not rain
    public static boolean takesShelter(NpcEntity npc) {
        return NpcAlarm.hides(npc) || npc.isBeingRainedOn() && !atTrade(npc) && !onShift(npc);
    }

    // Due in bed. An alarm keeps a commoner up, while a fighter is woken by its target. Nobody rests before they have been to one who fell
    public static boolean rests(NpcEntity npc) {
        return activity(npc) == Activity.REST && !NpcAlarm.hides(npc) && !npc.duties().mourns();
    }

    // Due at its bed: to rest or for shelter
    public static boolean staysIn(NpcEntity npc) {
        return rests(npc) || takesShelter(npc);
    }

    public static boolean onShift(NpcEntity npc) {
        return npc.isGuard() && activity(npc) == Activity.WORK;
    }

    // Its work hours, when it has stations to work at and nobody to mourn
    public static boolean atTrade(NpcEntity npc) {
        return activity(npc) == Activity.WORK && !npc.duties().mourns() && !npc.household().links().isEmpty();
    }

    // Where it should be at now, not fighting. At work a trade's stations in turn, each bed at its own place in the spread, or else where its duties take it
    public static Optional<BlockPos> link(NpcEntity npc) {
        List<BlockPos> links = npc.household().links();
        if(npc.getTarget() != null || staysIn(npc))
            return Optional.empty();
        if(!atTrade(npc))
            return npc.duties().place();
        long turn = Math.floorMod(npc.getEntityWorld().getTime() + offset(npc.household().bed().get()), (long) WORK_SPELL * links.size());
        return Optional.of(links.get((int) (turn / WORK_SPELL)));
    }

    // At its place, or with none round the bed, close to it while it stays in. One that hides stays where it is while an enemy is near its bed
    public static void setHome(NpcEntity npc) {
        if(npc.getTarget() != null) {
            chaseCentre(npc).ifPresentOrElse(centre -> npc.setPositionTarget(centre, CHASE_RADIUS), npc::clearPositionTarget);
            return;
        }
        if(activity(npc) == null) {
            // Not a resident: a wild NPC loiters round where it was born or left. An egg or a summon keeps the home it was given
            if(npc.isWild())
                npc.setPositionTarget(npc.wildHome(), HOME_RADIUS);
            return;
        }
        BlockPos home = npc.household().bed().get();
        int radius = HOME_RADIUS;
        Optional<BlockPos> link = link(npc);
        // A bed that is broken or replaced is not gone to: it wanders round where it was
        if(link.isPresent()) {
            home = link.get();
            radius = npc.duties().doing(Duties.Kind.ROUND) ? ROUND_RADIUS : shared(npc, home) ? SHARED_RADIUS : STATION_RADIUS;
        } else if(NpcAlarm.hides(npc) && NpcAlarm.isUnsafe(npc, home)) {
            // It does not run into the enemy to hide
            home = npc.getBlockPos();
            radius = STATION_RADIUS;
        } else if(npc.isPrisoner() || staysIn(npc) && Residents.tagged(npc.getEntityWorld(), home))
            radius = STATION_RADIUS;
        npc.setPositionTarget(home, radius);
    }

    // Somebody else stands at the link and this one is right beside them: behind them in the way in, not past a wall
    private static boolean shared(NpcEntity npc, BlockPos link) {
        return !npc.getEntityWorld().getEntitiesByClass(NpcEntity.class, npc.getBoundingBox().expand(BESIDE), other -> other != npc
                && other.squaredDistanceTo(npc) < BESIDE * BESIDE && atStation(other, link)).isEmpty();
    }

    // Inside the ring round its home point, or with none. A guard on its way to a far post has the ring round its bed as well
    private static boolean inRing(NpcEntity npc, BlockPos pos, int radius) {
        return !npc.hasPositionTarget() || npc.getPositionTarget().isWithinDistance(pos, radius)
                || Duties.guarding(npc) && npc.household().bed().filter(bed -> bed.isWithinDistance(pos, radius)).isPresent();
    }

    // Within a chase of the middle of its site
    private static boolean onSite(NpcEntity npc, BlockPos pos) {
        return npc.household().refuge().filter(refuge -> pos.isWithinDistance(refuge.centre(), CHASE_RADIUS)).isPresent();
    }

    private static boolean inChaseRing(NpcEntity npc, BlockPos pos) {
        return inRing(npc, pos, CHASE_RADIUS) || onSite(npc, pos);
    }

    // A fleeing commoner hops to spots round itself, which an anchor would corner. A fighter has where its duties took it, or its bed, or where it was born or left, else none
    private static Optional<BlockPos> chaseCentre(NpcEntity npc) {
        if(!npc.fights())
            return Optional.empty();
        if(!npc.isResident())
            return Optional.ofNullable(npc.wildHome());
        BlockPos home = npc.duties().place().orElse(npc.household().bed().get());
        // Once it has followed an enemy out of that ring and is on its site, the ring is round the middle
        if(!home.isWithinDistance(npc.getBlockPos(), CHASE_RADIUS) && onSite(npc, npc.getBlockPos()))
            return Optional.of(BlockPos.ofFloored(npc.household().refuge().get().centre()));
        return Optional.of(home);
    }

    public static boolean atStation(NpcEntity npc, BlockPos station) {
        return npc.getBlockPos().isWithinDistance(station, STATION_RADIUS);
    }

    // Standing or sitting at the place it should be at now
    public static boolean atPlace(NpcEntity npc) {
        return npc.isInPositionTargetRange() && link(npc).filter(npc.getPositionTarget()::equals).isPresent();
    }

    // An enemy a fighter may take on sight: in view inside the ring round its home point
    public static boolean inSight(NpcEntity npc, LivingEntity target) {
        return inRing(npc, target.getBlockPos(), Duties.guarding(npc) ? GUARD_SIGHT_RADIUS : SIGHT_RADIUS);
    }

    // An enemy it heard of and may look for: where it could follow it to
    public static boolean inChase(NpcEntity npc, LivingEntity target) {
        return npc.isInRange(target, CALL_RADIUS) && inChaseRing(npc, target.getBlockPos());
    }

    // An enemy it may take or keep: any threat to a commoner, to a fighter any while it is inside its own chase ring, or one at its heels
    public static boolean withinReach(NpcEntity npc, LivingEntity target) {
        return inChaseRing(npc, npc.getBlockPos()) || !npc.isFighter() || npc.squaredDistanceTo(target) <= DEFENCE * DEFENCE;
    }
}

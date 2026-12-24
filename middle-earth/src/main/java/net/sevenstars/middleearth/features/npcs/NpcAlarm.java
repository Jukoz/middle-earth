package net.sevenstars.middleearth.features.npcs;

import net.minecraft.SharedConstants;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.settlement.Residents;

import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.stream.Stream;

public class NpcAlarm {
    // Vanilla forgets attackers after 5 seconds, which would end fights with neutrals
    private static final long MEMORY_TICKS = SharedConstants.TICKS_PER_MINUTE;
    // Blows of a friendly player let go within that time, as they can be a slip in a melee. More are a grudge
    private static final int FORGIVEN = 2;
    // Blocks within which one on its way to hide minds an enemy
    private static final double SHUN_RANGE = 32;
    // Blocks from a bed within which an enemy keeps it from being chosen to hide at
    private static final double UNSAFE = 24;
    // Blocks from a neighbour's bed it hides at within which an enemy drives it out
    private static final double AT_DOOR = 8;
    // Blocks within which a neighbour is whose bed it may run to instead
    private static final double NEIGHBOUR = 64;
    // Blocks round an enemy within which its band is called about with it
    private static final double BAND_RANGE = 16;
    // On one enemy, before the next goes for another
    private static final int ENOUGH = 2;
    // Blocks within which an enemy is not left to others or passed by
    public static final double AT_HAND = 4;
    // Blocks from an enemy between which one alone waits for company: nearer it is in the fight already
    private static final double STAND_OFF = 12, STAND_OFF_END = 24;
    // Blocks round that enemy within which others are of one band with it
    private static final double PAIR_RANGE = 8;
    // Blocks within which another is company
    private static final double COMPANY = 4;
    // Blocks within which those on their way are worth waiting for
    private static final double FOLLOWERS = 48;
    // Blocks by which one after a commoner counts as nearer
    private static final double RESCUE = 8;
    // Blocks from one who fell within which the others come to the spot
    private static final double MOURN_RANGE = 32;

    // By offender, not saved
    private final Map<UUID, Blows> blows = new HashMap<>();
    // Enemy to the tick it may shout about it again, after its own shout or one in its hearing. Until then a commoner hides and a fighter looks for it. Not saved
    private final Map<UUID, Long> heard = new HashMap<>();
    // Enemy to the tick it may call for help against it again, after its own call or one it came to. Not saved
    private final Map<UUID, Long> called = new HashMap<>();

    private record Blows(int count, long lapse) {
        // A slip does not put off the end of the others, a grudge starts its time again
        Blows plus(Blows more) {
            int sum = count + more.count;
            return new Blows(sum, sum > FORGIVEN ? more.lapse : lapse);
        }
    }

    public boolean hasGrudgeAgainst(Entity other, long now) {
        Blows from = blows.get(other.getUuid());
        return from != null && from.count > FORGIVEN && from.lapse > now;
    }

    // A commoner that heard of an enemy a short while ago. It keeps to its house, or to a neighbour's
    public static boolean hides(NpcEntity npc) {
        return !npc.isFighter() && npc.alarm().known(npc.getEntityWorld()).findAny().isPresent();
    }

    // The bed it hides at: its own, the nearest of a neighbour while an enemy is near that, or its own again when each has one near
    // At a neighbour's it stays there until an enemy is at the door or the alarm is over
    public static BlockPos shelter(NpcEntity npc) {
        BlockPos own = npc.household().bed().orElseThrow();
        List<LivingEntity> enemies = npc.alarm().known(npc.getEntityWorld()).toList();
        BiPredicate<BlockPos, Double> clear = (bed, range) -> enemies.stream().noneMatch(enemy -> bed.isWithinDistance(enemy.getEntityPos(), range));
        List<BlockPos> beds = mates(npc, NEIGHBOUR).stream().flatMap(mate -> mate.household().bed().stream())
                .filter(bed -> Residents.tagged(npc.getEntityWorld(), bed)).toList();
        // The last one it chose: the spot stays when a flight clears the home point
        BlockPos bound = npc.getPositionTarget();
        if(beds.contains(bound) && clear.test(bound, AT_DOOR))
            return bound;
        return clear.test(own, UNSAFE) ? own
                : beds.stream().filter(bed -> clear.test(bed, UNSAFE)).min(Comparator.comparingDouble(bed -> bed.getSquaredDistance(npc.getEntityPos()))).orElse(own);
    }

    // Whom one in flight runs to
    public static Optional<NpcEntity> helper(NpcEntity npc) {
        return mates(npc, NpcSchedule.CALL_RADIUS).stream().filter(mate -> mate.isFighter() && !mate.isSleeping()).min(Comparator.comparingDouble(npc::squaredDistanceTo));
    }

    // One it heard of a short while ago
    public static Optional<LivingEntity> wanted(NpcEntity npc) {
        return pick(npc, npc.alarm().known(npc.getEntityWorld()));
    }

    // Of those it may go for, in sight or not, the nearest that is at hand or that not enough others are on, or else the nearest
    public static <T extends LivingEntity> Optional<T> pick(NpcEntity npc, Stream<T> among) {
        List<T> enemies = among.filter(enemy -> NpcSchedule.inChase(npc, enemy) && npc.canTarget(enemy))
                .sorted(Comparator.comparingDouble(enemy -> rank(npc, enemy))).toList();
        return enemies.stream().filter(enemy -> isAtHand(npc, enemy) || !isTakenOn(npc, enemy)).findFirst().or(() -> enemies.stream().findFirst());
    }

    public static boolean isAtHand(NpcEntity npc, LivingEntity enemy) {
        return npc.isInRange(enemy, AT_HAND);
    }

    // Its distance. A mob after a commoner of its own side counts as nearer, though never before one at hand
    private static double rank(NpcEntity npc, LivingEntity enemy) {
        double distance = npc.distanceTo(enemy);
        return isAtHand(npc, enemy) || !huntsCommoner(npc, enemy) ? distance : Math.max(AT_HAND, distance - RESCUE);
    }

    private static boolean huntsCommoner(NpcEntity npc, LivingEntity enemy) {
        return enemy instanceof MobEntity mob && mob.getTarget() instanceof NpcEntity victim && !victim.isFighter() && isMate(victim, npc);
    }

    // Close to a band with no company, while others fight that band too and none of them is nearer to this enemy. Nobody waits while the band is after a commoner
    public static boolean isAhead(NpcEntity npc, LivingEntity enemy) {
        if(npc.isInRange(enemy, STAND_OFF) || !npc.isInRange(enemy, STAND_OFF_END))
            return false;
        List<LivingEntity> band = npc.getEntityWorld().getEntitiesByClass(LivingEntity.class, enemy.getBoundingBox().expand(PAIR_RANGE), npc::canTarget);
        // A rider and its mount are one
        if(band.stream().map(NpcRelations::judged).distinct().count() < 2 || band.stream().anyMatch(one -> huntsCommoner(npc, one)))
            return false;
        List<NpcEntity> others = mates(npc, FOLLOWERS).stream().filter(mate -> mate.fights() && band.contains(mate.getTarget())).toList();
        return !others.isEmpty() && others.stream().noneMatch(mate -> mate.isInRange(npc, COMPANY) || mate.distanceTo(enemy) < npc.distanceTo(enemy));
    }

    // Those who run from it are not on it
    private static boolean isTakenOn(NpcEntity npc, LivingEntity enemy) {
        return npc.getEntityWorld().getEntitiesByClass(NpcEntity.class, enemy.getBoundingBox().expand(NpcSchedule.CALL_RADIUS), other -> other != npc && other.getTarget() == enemy && other.fights()).size() >= ENOUGH;
    }

    // One it heard of is no news to call about, or an enemy nobody finds would be looked for without end
    public void goFor(NpcEntity npc, LivingEntity enemy) {
        long now = npc.getEntityWorld().getTime();
        if(!isOver(heard, enemy, now))
            remember(called, enemy, now);
        npc.setTarget(enemy);
    }

    // Heard of a short while ago and still alive
    private Stream<LivingEntity> known(World world) {
        long now = world.getTime();
        return heard.entrySet().stream().filter(entry -> entry.getValue() > now)
                .flatMap(entry -> world.getEntity(entry.getKey()) instanceof LivingEntity enemy && enemy.isAlive() ? Stream.of(enemy) : Stream.empty());
    }

    // The enemies its way to hide keeps clear of. One after it is fled from instead
    public static List<LivingEntity> shunned(NpcEntity npc) {
        if(!hides(npc) || npc.getTarget() != null)
            return List.of();
        return npc.getEntityWorld().getEntitiesByClass(LivingEntity.class, npc.getBoundingBox().expand(SHUN_RANGE),
                EntityPredicates.VALID_LIVING_ENTITY.and(EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR).and(other -> NpcRelations.isEnemy(npc, other)));
    }

    public void bearGrudge(Entity offender, long now) {
        count(offender, FORGIVEN + 1, now);
    }

    private void count(Entity offender, int count, long now) {
        blows.values().removeIf(old -> old.lapse <= now);
        blows.merge(offender.getUuid(), new Blows(count, now + MEMORY_TICKS), Blows::plus);
    }

    // Friends are forgiven, a player only so often
    void struckBy(ServerWorld world, NpcEntity npc, LivingEntity attacker) {
        long now = world.getTime();
        Entity offender = NpcRelations.judged(attacker);
        if(!NpcRelations.regards(npc, offender).isFriendly())
            bearGrudge(offender, now);
        else if(offender instanceof PlayerEntity player) {
            count(player, 1, now);
            if(!hasGrudgeAgainst(player, now))
                NpcSpeech.tell(npc, player, NpcSpeech.Tone.WRONGED);
        }
    }

    // No slip: its site turns on a player it had no quarrel with, called about before or not. An enemy may still pick them off one by one
    void killedBy(ServerWorld world, NpcEntity npc, @Nullable Entity killer) {
        if(killer == null || !(NpcRelations.judged(killer) instanceof PlayerEntity player) || NpcRelations.isEnemy(npc, player))
            return;
        bearGrudge(player, world.getTime());
        raise(world, npc, player);
    }

    // When it is safe those near go to where it fell
    static void mourn(NpcEntity fallen) {
        for(NpcEntity mate : mates(fallen, MOURN_RANGE))
            mate.household().bed().ifPresent(bed -> mate.duties().mourn(bed, fallen.getBlockPos()));
    }

    // The enemy and its band, once a minute. One called about a short while ago brings up no others, or two nobody finds would keep the alarm up without end
    public void call(ServerWorld world, NpcEntity caller, LivingEntity target) {
        long now = world.getTime();
        if(!isOver(called, NpcRelations.judged(target), now))
            return;
        raise(world, caller, target);
        for(NpcEntity other : world.getEntitiesByClass(NpcEntity.class, target.getBoundingBox().expand(BAND_RANGE), caller::canTarget))
            if(isOver(called, NpcRelations.judged(other), now))
                raise(world, caller, other);
    }

    // Commoners hide, the caller too once it is out of danger. A fighter with nobody to fight goes for the enemy by its search goal
    // A player with a grudge is called on too when no faction makes it an enemy, and the helpers share the grudge, as it can be their friend
    private void raise(ServerWorld world, NpcEntity caller, LivingEntity target) {
        long now = world.getTime();
        Entity offender = NpcRelations.judged(target);
        remember(called, offender, now);
        boolean wronged = offender instanceof PlayerEntity && hasGrudgeAgainst(offender, now);
        if(!NpcRelations.isEnemy(caller, offender) && !wronged)
            return;
        if(offender instanceof PlayerEntity player && isOver(heard, player, now))
            NpcSpeech.tell(caller, player, NpcSpeech.Tone.FOE);
        remember(heard, offender, now);
        for(NpcEntity mate : mates(caller, NpcSchedule.CALL_RADIUS)) {
            // One voice for all, those who stay out of it too. They can still call for help when it is their turn
            remember(mate.alarm().heard, offender, now);
            LivingEntity fought = mate.getTarget();
            // One in a fight of its own is left to it, and one further from the enemy than it goes for it stays out of it
            boolean comes = fought == null && mate.isFighter() && mate.isInRange(target, NpcSchedule.CALL_RADIUS);
            // So that it does not call again itself
            if(comes)
                remember(mate.alarm().called, offender, now);
            // It shares the caller's grudge, against a friend of its own only when a player wronged the caller
            if((comes || fought != null && NpcRelations.judged(fought) == offender) && (wronged || !NpcRelations.regards(mate, offender).isFriendly()))
                mate.alarm().bearGrudge(offender, now);
        }
    }

    private static void remember(Map<UUID, Long> ends, Entity enemy, long now) {
        ends.values().removeIf(end -> end <= now);
        ends.put(enemy.getUuid(), now + MEMORY_TICKS);
    }

    private static boolean isOver(Map<UUID, Long> ends, Entity enemy, long now) {
        return ends.getOrDefault(enemy.getUuid(), 0L) <= now;
    }

    private static List<NpcEntity> mates(NpcEntity npc, double range) {
        return npc.getEntityWorld().getEntitiesByClass(NpcEntity.class, npc.getBoundingBox().expand(range), other -> isMate(other, npc));
    }

    // A friend of the same site or the same party
    private static boolean isMate(NpcEntity npc, NpcEntity caller) {
        return npc != caller && npc.isTeammate(caller) && (sameSite(npc, caller) || npc.party().equals(caller.party()));
    }

    private static boolean sameSite(NpcEntity a, NpcEntity b) {
        return a.household().refuge().isPresent() && a.household().refuge().equals(b.household().refuge());
    }
}

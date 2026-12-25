package net.sevenstars.middleearth.features.npcs;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

// Which enemy it goes for
public class NpcTargets {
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
        return enemy instanceof MobEntity mob && mob.getTarget() instanceof NpcEntity victim && !victim.isFighter() && NpcRelations.isMate(victim, npc);
    }

    // Close to a band with no company, while others fight that band too and none of them is nearer to this enemy. Nobody waits while the band is after a commoner
    public static boolean isAhead(NpcEntity npc, LivingEntity enemy) {
        if(npc.isInRange(enemy, STAND_OFF) || !npc.isInRange(enemy, STAND_OFF_END))
            return false;
        List<LivingEntity> band = npc.getEntityWorld().getEntitiesByClass(LivingEntity.class, enemy.getBoundingBox().expand(PAIR_RANGE), npc::canTarget);
        // A rider and its mount are one
        if(band.stream().map(NpcRelations::judged).distinct().count() < 2 || band.stream().anyMatch(one -> huntsCommoner(npc, one)))
            return false;
        List<NpcEntity> others = NpcRelations.mates(npc, FOLLOWERS).stream().filter(mate -> mate.fights() && band.contains(mate.getTarget())).toList();
        return !others.isEmpty() && others.stream().noneMatch(mate -> mate.isInRange(npc, COMPANY) || mate.distanceTo(enemy) < npc.distanceTo(enemy));
    }

    // Those who run from it are not on it
    private static boolean isTakenOn(NpcEntity npc, LivingEntity enemy) {
        return npc.getEntityWorld().getEntitiesByClass(NpcEntity.class, enemy.getBoundingBox().expand(NpcSchedule.CALL_RADIUS), other -> other != npc && other.getTarget() == enemy && other.fights()).size() >= ENOUGH;
    }
}

package net.sevenstars.middleearth.features.npcs;

import net.minecraft.SharedConstants;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class NpcAlarm {
    // Vanilla forgets attackers after 5 seconds, which would end fights with neutrals
    private static final long MEMORY_TICKS = SharedConstants.TICKS_PER_MINUTE;
    // Blows of a friendly player let go within that time, as they can be a slip in a melee. More are a grudge
    private static final int FORGIVEN = 2;
    // Blocks within which one on its way to hide minds an enemy
    private static final double SHUN_RANGE = 32;

    // By offender, not saved
    private final Map<UUID, Blows> blows = new HashMap<>();
    // Enemy to the tick it may shout about it again, after its own shout or one in its hearing. A commoner hides until then. Not saved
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

    // A commoner that heard of an enemy a short while ago. It keeps to its house, or with none to where it belongs
    public static boolean hides(NpcEntity npc) {
        long now = npc.getEntityWorld().getTime();
        return !npc.isFighter() && npc.alarm().heard.values().stream().anyMatch(end -> end > now);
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

    // Once a minute for each enemy
    public void call(ServerWorld world, NpcEntity caller, LivingEntity target) {
        if(isOver(called, NpcRelations.judged(target), world.getTime()))
            raise(world, caller, target);
    }

    // Commoners hide, the caller too once it is out of danger. Each helper is told the enemy struck it, and its revenge goal does the rest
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
        double range = caller.getAttributeValue(EntityAttributes.FOLLOW_RANGE);
        for(NpcEntity mate : world.getEntitiesByClass(NpcEntity.class, caller.getBoundingBox().expand(range), other -> isMate(other, caller))) {
            // One voice for all, those who stay out of it too. They can still call for help when it is their turn
            remember(mate.alarm().heard, offender, now);
            LivingEntity fought = mate.getTarget();
            // One in a fight of its own is left to it, and one further from the enemy than it follows would drop it the next tick
            boolean comes = fought == null && mate.isFighter() && follows(mate, target);
            if(wronged && (comes || fought != null && NpcRelations.judged(fought) == offender))
                mate.alarm().bearGrudge(offender, now);
            if(comes) {
                remember(mate.alarm().called, offender, now);
                mate.setAttacker(target);
            }
        }
    }

    private static void remember(Map<UUID, Long> ends, Entity enemy, long now) {
        ends.values().removeIf(end -> end <= now);
        ends.put(enemy.getUuid(), now + MEMORY_TICKS);
    }

    private static boolean isOver(Map<UUID, Long> ends, Entity enemy, long now) {
        return ends.getOrDefault(enemy.getUuid(), 0L) <= now;
    }

    // A friend of the same site or the same party
    private static boolean isMate(NpcEntity npc, NpcEntity caller) {
        return npc != caller && npc.isTeammate(caller) && (sameSite(npc, caller) || npc.party().equals(caller.party()));
    }

    private static boolean follows(NpcEntity helper, LivingEntity target) {
        double range = helper.getAttributeValue(EntityAttributes.FOLLOW_RANGE);
        return helper.squaredDistanceTo(target) <= range * range;
    }

    private static boolean sameSite(NpcEntity a, NpcEntity b) {
        return a.household().refuge().isPresent() && a.household().refuge().equals(b.household().refuge());
    }
}

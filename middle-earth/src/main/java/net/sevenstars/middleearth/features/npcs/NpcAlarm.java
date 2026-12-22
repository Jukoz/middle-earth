package net.sevenstars.middleearth.features.npcs;

import net.minecraft.SharedConstants;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NpcAlarm {
    // Vanilla forgets attackers after 5 seconds, which would end fights with neutrals
    private static final long GRUDGE_TICKS = SharedConstants.TICKS_PER_MINUTE;
    // Blows of a friendly player let go within a grudge's time, as they can be a slip in a melee. The next one is a grudge
    private static final int FORGIVEN = 2;

    // Offender to the tick the grudge ends, not saved
    private final Map<UUID, Long> grudges = new HashMap<>();
    // Friendly player to its blows so far, not saved
    private final Map<UUID, Slips> slips = new HashMap<>();
    // Last target called about or answered, until the tick the call may be made again: once per enemy a minute, and helpers do not call in turn
    private @Nullable UUID raised;
    private long raisedUntil;

    private record Slips(int blows, long end) {
    }

    public void bearGrudge(Entity offender, long now) {
        grudges.values().removeIf(end -> end <= now);
        grudges.put(offender.getUuid(), now + GRUDGE_TICKS);
    }

    public boolean hasGrudgeAgainst(Entity other, long now) {
        return grudges.getOrDefault(other.getUuid(), 0L) > now;
    }

    // Counts the blow, and says whether it is let go
    public boolean forgives(PlayerEntity friend, long now) {
        slips.values().removeIf(slip -> slip.end() <= now);
        return slips.merge(friend.getUuid(), new Slips(1, now + GRUDGE_TICKS), (old, blow) -> new Slips(old.blows() + 1, blow.end())).blows() <= FORGIVEN;
    }

    // Each helper is told the enemy struck it, and its revenge goal does the rest. A player with a grudge is called on
    // too when no faction makes it an enemy, and the helpers share the grudge, as it can be their friend
    public void call(ServerWorld world, NpcEntity caller, LivingEntity target) {
        long now = world.getTime();
        if(target.getUuid().equals(raised) && now < raisedUntil)
            return;
        stamp(target, now);
        boolean wronged = target instanceof PlayerEntity && hasGrudgeAgainst(target, now);
        if(!NpcRelations.isEnemy(caller, target) && !wronged)
            return;
        // One voice for all who come, none if it was its death
        if(target instanceof PlayerEntity player && caller.isAlive())
            NpcSpeech.tell(caller, player, NpcSpeech.Tone.FOE);
        double range = caller.getAttributeValue(EntityAttributes.FOLLOW_RANGE);
        // One further from the enemy than it follows would drop it the next tick
        for(NpcEntity helper : world.getEntitiesByClass(NpcEntity.class, caller.getBoundingBox().expand(range), other -> answers(other, caller) && follows(other, target))) {
            helper.alarm().stamp(target, now);
            if(wronged)
                helper.alarm().bearGrudge(target, now);
            helper.setAttacker(target);
        }
    }

    private void stamp(LivingEntity target, long now) {
        raised = target.getUuid();
        raisedUntil = now + GRUDGE_TICKS;
    }

    // A friend of the same site or the same party, free to fight. One in a fight of its own is left to it
    private static boolean answers(NpcEntity helper, NpcEntity caller) {
        return helper != caller && helper.isFighter() && helper.getTarget() == null && helper.isTeammate(caller)
                && (sameSite(helper, caller) || helper.party().equals(caller.party()));
    }

    private static boolean follows(NpcEntity helper, LivingEntity target) {
        double range = helper.getAttributeValue(EntityAttributes.FOLLOW_RANGE);
        return helper.squaredDistanceTo(target) <= range * range;
    }

    private static boolean sameSite(NpcEntity a, NpcEntity b) {
        return a.household().refuge().isPresent() && a.household().refuge().equals(b.household().refuge());
    }
}

package net.sevenstars.middleearth.features.npcs;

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
    private static final long GRUDGE_TICKS = 20 * 60;

    // Offender to the tick the grudge ends, not saved
    private final Map<UUID, Long> grudges = new HashMap<>();
    // Last target called about or answered, until the tick the call may be made again: once per enemy a minute, and helpers do not call in turn
    private @Nullable UUID raised;
    private long raisedUntil;

    public void bearGrudge(Entity offender, long now) {
        grudges.values().removeIf(end -> end <= now);
        grudges.put(offender.getUuid(), now + GRUDGE_TICKS);
    }

    public boolean hasGrudgeAgainst(Entity other, long now) {
        return grudges.getOrDefault(other.getUuid(), 0L) > now;
    }

    // Each helper is told the enemy struck it; its revenge goal does the rest. A player who struck the caller is called on
    // too when no faction makes it an enemy: a friend's blow bears no grudge, and a grudge against a creature calls nobody
    public void call(ServerWorld world, NpcEntity caller, LivingEntity target) {
        long now = world.getTime();
        if(target.getUuid().equals(raised) && now < raisedUntil)
            return;
        stamp(target, now);
        if(!NpcRelations.isEnemy(caller, target) && !(target instanceof PlayerEntity && hasGrudgeAgainst(target, now)))
            return;
        double range = caller.getAttributeValue(EntityAttributes.FOLLOW_RANGE);
        for(NpcEntity helper : world.getEntitiesByClass(NpcEntity.class, caller.getBoundingBox().expand(range), other -> answers(other, caller))) {
            helper.alarm().stamp(target, now);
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
                && (sameSite(helper, caller) || helper.party().key(helper).equals(caller.party().key(caller)));
    }

    private static boolean sameSite(NpcEntity a, NpcEntity b) {
        return a.household().refuge().isPresent() && a.household().refuge().equals(b.household().refuge());
    }
}

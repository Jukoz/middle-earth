package net.sevenstars.middleearth.features.npcs;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.entity.EntityTypeTagsME;
import net.sevenstars.middleearth.resources.StateSaverAndLoader;
import net.sevenstars.middleearth.resources.datas.common.AffinityLevel;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.datas.factions.Faction;

import java.util.List;
import java.util.Optional;

public final class NpcRelations {
    // How the npc regards the other. A grudge makes an enemy, standing decides the rest
    public static AffinityLevel regards(NpcEntity npc, Entity other) {
        Entity judged = judged(other);
        if(judged == npc)
            return AffinityLevel.ALLY;
        if(!takeSides(npc, judged))
            return AffinityLevel.NEUTRAL;
        if(npc.alarm().hasGrudgeAgainst(judged, npc.getEntityWorld().getTime()))
            return AffinityLevel.HOSTILE;
        return standing(npc, judged);
    }

    // Hostile by faction or kind, not only by a grudge
    public static boolean isEnemy(NpcEntity npc, Entity other) {
        Entity judged = judged(other);
        return judged != npc && takeSides(npc, judged) && standing(npc, judged) == AffinityLevel.HOSTILE;
    }

    // A prisoner takes no side
    private static boolean takeSides(NpcEntity npc, Entity judged) {
        return !npc.isPrisoner() && !(judged instanceof NpcEntity otherNpc && otherNpc.isPrisoner());
    }

    // A mount is judged by its rider, and its blows are the rider's
    static Entity judged(Entity other) {
        Entity rider = other.getControllingPassenger();
        return rider != null && rider != other ? rider : other;
    }

    // By faction and kind
    private static AffinityLevel standing(NpcEntity npc, Entity other) {
        Faction own = npc.faction();
        if(other instanceof NpcEntity otherNpc)
            return own.affinityToward(otherNpc.faction().getId());
        if(other instanceof PlayerEntity player)
            return ofPlayer(own, player);
        return ofCreature(own, other);
    }

    // A player with no faction rewards a kill, so does an enemy of the npc's faction
    public static boolean rewards(NpcEntity npc, PlayerEntity player) {
        Faction own = npc.faction();
        return playerFaction(player).map(faction -> own.affinityToward(faction) == AffinityLevel.HOSTILE).orElse(true);
    }

    private static Optional<Identifier> playerFaction(PlayerEntity player) {
        return Optional.ofNullable(StateSaverAndLoader.getPlayerState(player).getFaction());
    }

    private static AffinityLevel ofPlayer(Faction own, PlayerEntity player) {
        if(player.getEntityWorld().isClient())
            return AffinityLevel.NEUTRAL;
        // Good factions leave a player with no faction alone
        return playerFaction(player).map(own::affinityToward)
                .orElse(own.getDisposition() == DispositionType.GOOD ? AffinityLevel.NEUTRAL : AffinityLevel.HOSTILE);
    }

    private static AffinityLevel ofCreature(Faction own, Entity other) {
        EntityType<?> type = other.getType();
        if(own.isFriendlyTo(type))
            return AffinityLevel.FRIENDLY;
        // A tame beast is nobody's enemy
        if(other instanceof AbstractHorseEntity beast && beast.isTame())
            return AffinityLevel.NEUTRAL;
        // Not every monster is in the tag, so go by vanilla's marker too
        if(type.isIn(EntityTypeTagsME.NPC_ENEMIES) || other instanceof Monster)
            return AffinityLevel.HOSTILE;
        return AffinityLevel.NEUTRAL;
    }

    static List<NpcEntity> mates(NpcEntity npc, double range) {
        return npc.getEntityWorld().getEntitiesByClass(NpcEntity.class, npc.getBoundingBox().expand(range), other -> isMate(other, npc));
    }

    // A friend of the same site or the same party
    static boolean isMate(NpcEntity npc, NpcEntity caller) {
        return npc != caller && npc.isTeammate(caller) && (sameSite(npc, caller) || npc.party().equals(caller.party()));
    }

    private static boolean sameSite(NpcEntity a, NpcEntity b) {
        return a.household().refuge().isPresent() && a.household().refuge().equals(b.household().refuge());
    }
}

package net.sevenstars.middleearth.entity.goals;

import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcRelations;

// Targets the npcs that count this mob as an enemy
public class TargetEnemyNpcGoal extends ActiveTargetGoal<NpcEntity> {
    public TargetEnemyNpcGoal(MobEntity mob) {
        super(mob, NpcEntity.class, true, (target, world) -> target instanceof NpcEntity npc && NpcRelations.isEnemy(npc, mob));
    }
}

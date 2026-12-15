package net.sevenstars.middleearth.features.npcs.ai.goal;

import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.Difficulty;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.FactionLookup;
import net.sevenstars.middleearth.utils.PlayerUtil;

public class TargetPlayerDiplomacyGoal extends ActiveTargetGoal<PlayerEntity> {
    NpcEntity mob;
    public TargetPlayerDiplomacyGoal(NpcEntity mob) {
        super(mob, PlayerEntity.class, true);
        this.mob = mob;
    }

    @Override
    public boolean canStart() {
        if (mob.getEntityWorld().getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        } else {
            if(mob.getTarget() instanceof PlayerEntity playerEntity && !playerEntity.isCreative() && !playerEntity.isSpectator()) {
                try {
                    Faction currentFaction = FactionLookup.getFactionById(mob.getEntityWorld(), mob.getFactionIdentifier());
                    if(currentFaction == null)
                        return true;
                    Faction playerFaction = PlayerUtil.fetchFaction(playerEntity);
                    if(playerFaction != null && !currentFaction.isHostileToward(playerFaction.getId())) return false;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            return super.canStart();
        }
    }
}

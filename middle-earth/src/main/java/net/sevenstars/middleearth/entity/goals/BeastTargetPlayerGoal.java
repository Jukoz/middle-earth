package net.sevenstars.middleearth.entity.goals;

import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.Difficulty;
import net.sevenstars.middleearth.entity.beasts.AbstractBeastEntity;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

public class BeastTargetPlayerGoal extends ActiveTargetGoal<PlayerEntity> {
    public BeastTargetPlayerGoal(AbstractBeastEntity mob) {
        super(mob, PlayerEntity.class, true, (target, world) -> target instanceof PlayerEntity player && isEnemy(mob, player));
    }

    // The predicate also covers sight and range
    @Override
    public boolean shouldContinue() {
        return super.shouldContinue() && this.mob.getTarget() instanceof PlayerEntity player
                && this.targetPredicate.test(getServerWorld(this.mob), this.mob, player);
    }

    private static boolean isEnemy(AbstractBeastEntity mob, PlayerEntity player) {
        if(mob.getEntityWorld().getDifficulty() == Difficulty.PEACEFUL || mob.isTame() || player == mob.getOwner()) {
            return false;
        }
        return PlayerDataService.getPlayerDisposition(player, player.getEntityWorld()) != mob.getDisposition();
    }
}

package net.sevenstars.middleearth.entity.goals;

import net.sevenstars.middleearth.entity.beasts.warg.GaurhothPelt;
import net.sevenstars.middleearth.entity.beasts.warg.WargEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.Difficulty;
import net.sevenstars.middleearth.entity.beasts.AbstractBeastEntity;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

public class BeastTargetPlayerGoal extends ActiveTargetGoal<PlayerEntity> {
    AbstractBeastEntity mob;
    DispositionType beastDispositionType;

    public BeastTargetPlayerGoal(AbstractBeastEntity mob, DispositionType beastDispositionType) {
        super(mob, PlayerEntity.class, true);
        this.mob = mob;
        this.beastDispositionType = beastDispositionType;
    }

    @Override
    public boolean canStart() {
        return super.canStart() && canTargetMob();
    }

    @Override
    public boolean shouldContinue() {
        return super.shouldContinue() && canTargetMob();
    }

    private boolean canTargetMob(){
        if(this.mob.getEntityWorld() instanceof ServerWorld serverWorld) {
            PlayerEntity player = serverWorld.getClosestPlayer(this.targetPredicate, this.mob, this.mob.getX(), this.mob.getEyeY(), this.mob.getZ());;
            if(player == null || mob.getEntityWorld().getDifficulty() == Difficulty.PEACEFUL || mob.isTame() || player == mob.getOwner()){
                return false;
            }
            // a full Gaurhoth pelt passes for one of their own among the wargs of Taur-nu-Fuin
            if(mob instanceof WargEntity && GaurhothPelt.isDisguised(player, mob)){
                return false;
            }
            if(beastDispositionType != null){
                return PlayerDataService.getPlayerDisposition(player, player.getEntityWorld()) != beastDispositionType;
            }
            return true;
        }
        return false;
    }
}

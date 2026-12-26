package net.sevenstars.middleearth.entity.goals;

import net.minecraft.entity.ai.goal.Goal;
import net.sevenstars.middleearth.entity.beasts.trolls.BoulderTrollEntity;

import java.util.EnumSet;

public class TrollSmashGoal extends Goal {
    private final BoulderTrollEntity troll;
    private int nextSmashAge;

    public TrollSmashGoal(BoulderTrollEntity troll) {
        this.troll = troll;
        this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        return this.troll.canSmash() && this.troll.age >= this.nextSmashAge && !this.troll.isThrowing() && !this.troll.isSitting();
    }

    @Override
    public boolean shouldContinue() {
        return this.troll.isSmashing();
    }

    @Override
    public void start() {
        this.troll.getNavigation().stop();
        this.troll.startSmash();
        this.nextSmashAge = this.troll.age + BoulderTrollEntity.SMASH_COOLDOWN;
    }
}

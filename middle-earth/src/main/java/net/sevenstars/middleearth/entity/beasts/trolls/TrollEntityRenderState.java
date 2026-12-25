package net.sevenstars.middleearth.entity.beasts.trolls;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.AnimationState;

@Environment(EnvType.CLIENT)
public class TrollEntityRenderState extends LivingEntityRenderState {
    public final AnimationState attackAnimationState = new AnimationState();
    public final AnimationState chargeAnimationState = new AnimationState();
    public final AnimationState throwingAnimationState = new AnimationState();
    public final AnimationState smashingAnimationState = new AnimationState();

    public void copyAnimationStates(BoulderTrollEntity troll) {
        this.attackAnimationState.copyFrom(troll.attackAnimationState);
        this.chargeAnimationState.copyFrom(troll.chargeAnimationState);
        this.throwingAnimationState.copyFrom(troll.throwingAnimationState);
        this.smashingAnimationState.copyFrom(troll.smashingAnimationState);
    }
}

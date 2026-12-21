package net.sevenstars.of_beasts_and_wild_things.entity.waterfowl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.animation.Animation;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class WaterfowlModel extends EntityModel<WaterfowlRenderState> {
    private final ModelPart head;
    private final Animation walk, swim, eat, waterEat, preen, ruffle, attack;

    public WaterfowlModel(ModelPart root) {
        super(root);
        head = root.getChild("root").getChild("body").getChild("headandneck");
        walk = WaterfowlAnimations.WALK.createAnimation(root);
        swim = WaterfowlAnimations.SWIM.createAnimation(root);
        eat = WaterfowlAnimations.EATING.createAnimation(root);
        waterEat = WaterfowlAnimations.EATINGINZEWATER.createAnimation(root);
        preen = WaterfowlAnimations.WINGCLEAN.createAnimation(root);
        ruffle = WaterfowlAnimations.WINGRUFFLE.createAnimation(root);
        attack = WaterfowlAnimations.ATTACK.createAnimation(root);
    }

    @Override
    public void setAngles(WaterfowlRenderState state) {
        super.setAngles(state);
        if (state.swimState.isRunning()) swim.apply(state.swimState, state.age);
        else walk.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, 6.0F, 1.5F);
        waterEat.apply(state.waterEatState, state.age);
        eat.apply(state.eatState, state.age);
        preen.apply(state.preenState, state.age);
        ruffle.apply(state.ruffleState, state.age);
        attack.apply(state.attackState, state.age);
        head.yaw += MathHelper.clamp(state.relativeHeadYaw, -40F, 40F) * MathHelper.RADIANS_PER_DEGREE;
        head.pitch += MathHelper.clamp(state.pitch, -25F, 25F) * MathHelper.RADIANS_PER_DEGREE * 0.5F;
    }
}

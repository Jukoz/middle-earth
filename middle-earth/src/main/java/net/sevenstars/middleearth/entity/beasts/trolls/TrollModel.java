package net.sevenstars.middleearth.entity.beasts.trolls;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.animation.Animation;
import net.minecraft.client.render.entity.animation.AnimationDefinition;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public abstract class TrollModel extends EntityModel<TrollEntityRenderState> {
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final float headPitchOffset; // Degrees

    private final Animation walkingAnimation;
    private final Animation attackingAnimation;
    private final Animation chargingAnimation;
    private final Animation throwingAnimation;
    private final Animation smashingAnimation;

    protected TrollModel(ModelPart root, ModelPart head, ModelPart arms, float headPitchOffset, AnimationDefinition walking,
                         AnimationDefinition attacking, AnimationDefinition charging, AnimationDefinition throwing, AnimationDefinition smashing) {
        super(root);

        this.head = head;
        this.rightArm = arms.getChild("right_arm");
        this.leftArm = arms.getChild("left_arm");
        this.headPitchOffset = headPitchOffset;

        this.walkingAnimation = walking.createAnimation(root);
        this.attackingAnimation = attacking.createAnimation(root);
        this.chargingAnimation = charging.createAnimation(root);
        this.throwingAnimation = throwing.createAnimation(root);
        this.smashingAnimation = smashing.createAnimation(root);
    }

    @Override
    public void setAngles(TrollEntityRenderState state) {
        super.setAngles(state);
        this.setHeadAngles(state.relativeHeadYaw, state.pitch);

        if(state.chargeAnimationState.isRunning()) {
            this.chargingAnimation.apply(state.chargeAnimationState, state.age);
        }
        else {
            this.walkingAnimation.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, 1.0F, 2.5F);
        }

        // Keep the arms raised for the smash while the legs run
        if(state.smashingAnimationState.isRunning()) {
            this.rightArm.resetTransform();
            this.leftArm.resetTransform();
        }

        this.attackingAnimation.apply(state.attackAnimationState, state.age);
        this.throwingAnimation.apply(state.throwingAnimationState, state.age);
        this.smashingAnimation.apply(state.smashingAnimationState, state.age);
    }

    private void setHeadAngles(float headYaw, float headPitch) {
        headYaw = MathHelper.clamp(headYaw, -30.0F, 30.0F);
        headPitch = MathHelper.clamp(headPitch, -25.0F, 40.0F) + this.headPitchOffset;

        this.head.yaw = headYaw * 0.017453292F;
        this.head.pitch = headPitch * 0.017453292F;
    }
}

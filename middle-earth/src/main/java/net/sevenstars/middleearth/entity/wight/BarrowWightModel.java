package net.sevenstars.middleearth.entity.wight;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.animation.Animation;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.ModelWithArms;
import net.minecraft.client.render.entity.model.ModelWithHead;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;

public class BarrowWightModel extends EntityModel<BarrowWightRenderState> implements ModelWithArms<BarrowWightRenderState>, ModelWithHead {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;

    private final Animation idleAnimation;
    private final Animation walkingAnimation;
    private final Animation attackAnimation;
    private final Animation screamAnimation;
    private final Animation incantationAnimation;

    public BarrowWightModel(ModelPart root) {
        super(root);
        this.root = root.getChild("root");
        ModelPart torso = this.root.getChild("torso");
        this.head = torso.getChild("head");
        this.leftArm = torso.getChild("left_arm");
        this.rightArm = torso.getChild("right_arm");

        this.idleAnimation = BarrowWightAnimations.IDLE.createAnimation(root);
        this.walkingAnimation = BarrowWightAnimations.WALKING.createAnimation(root);
        this.attackAnimation = BarrowWightAnimations.ATTACK.createAnimation(root);
        this.screamAnimation = BarrowWightAnimations.SCREAM.createAnimation(root);
        this.incantationAnimation = BarrowWightAnimations.INCANTATION.createAnimation(root);
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData modelPartData = modelData.getRoot();
        ModelPartData root = modelPartData.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(0.5F, 12.0F, 0.0F));

        ModelPartData torso = root.addChild("torso", ModelPartBuilder.create(), ModelTransform.origin(-0.4286F, -1.65F, -0.0357F));

        ModelPartData body = torso.addChild("body", ModelPartBuilder.create().uv(0, 21)
                .cuboid(-4.0F, -6.5F, -2.0F, 8.0F, 13.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(-0.0714F, -5.85F, 0.0357F));

        ModelPartData head = torso.addChild("head", ModelPartBuilder.create().uv(34, 54)
                .cuboid(-3.0F, -2.5F, -3.5857F, 6.0F, 2.0F, 8.0F, new Dilation(0.0F))
                .uv(34, 60).cuboid(-2.0F, -2.5F, -3.5857F, 0.0F, 2.0F, 4.0F, new Dilation(0.0F))
                .uv(34, 60).mirrored().cuboid(2.0F, -2.5F, -3.5857F, 0.0F, 2.0F, 4.0F, new Dilation(0.0F)).mirrored(false)
                .uv(0, 0).cuboid(-4.0F, -8.5F, -3.5857F, 8.0F, 7.0F, 8.0F, new Dilation(0.0F))
                .uv(32, 0).cuboid(-4.0F, -8.5F, -3.5857F, 8.0F, 15.0F, 8.0F,
                        new Dilation(0.25F)), ModelTransform.origin(-0.0714F, -10.85F, -0.3786F));

        ModelPartData jaw = head.addChild("jaw", ModelPartBuilder.create().uv(2, 16).cuboid(-2.0F, 0.5F, -4.1F, 4.0F, 2.0F, 4.0F, new Dilation(0.0F))
                .uv(44, 47).cuboid(-2.0F, -3.5F, -2.1F, 4.0F, 4.0F, 2.0F, new Dilation(0.0F))
                .uv(58, 45).cuboid(-2.0F, -3.5F, -4.1F, 0.0F, 4.0F, 2.0F, new Dilation(0.0F))
                .uv(63, 45).cuboid(2.0F, -3.5F, -4.1F, 0.0F, 4.0F, 2.0F,
                        new Dilation(0.0F)), ModelTransform.origin(0.0F, -3.0F, 0.5143F));

        ModelPartData beard = jaw.addChild("beard", ModelPartBuilder.create().uv(24, 0)
                .cuboid(-2.0F, -1.5F, -0.5F, 4.0F, 7.0F, 1.0F,
                        new Dilation(0.0F)), ModelTransform.origin(0.0F, 2.0F, -3.7F));

        ModelPartData equipment = head.addChild("equipment", ModelPartBuilder.create(), ModelTransform.origin(0.0F, -1.5F, 1.4143F));

        ModelPartData hat = equipment.addChild("hat", ModelPartBuilder.create().uv(64, 0)
                .cuboid(-4.0F, -9.5F, -5.0F, 8.0F, 2.0F, 8.0F,
                        new Dilation(0.25F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));

        ModelPartData crown = equipment.addChild("crown", ModelPartBuilder.create().uv(64, 10)
                .cuboid(-4.0F, -12.5F, -5.0F, 8.0F, 5.0F, 8.0F,
                        new Dilation(0.25F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));

        ModelPartData crest = equipment.addChild("crest", ModelPartBuilder.create(), ModelTransform.origin(-0.5F, -3.0F, 0.0F));

        ModelPartData cube_r1 = crest.addChild("cube_r1", ModelPartBuilder.create().uv(67, 23)
                .cuboid(-5.0F, 2.0F, 2.0F, 2.0F, 10.0F, 7.0F,
                        new Dilation(0.0F)), ModelTransform.of(4.5F, 3.75F, -8.0F, 1.5708F, 0.0F, 0.0F));

        ModelPartData group = crest.addChild("group", ModelPartBuilder.create(), ModelTransform.origin(4.5F, 3.75F, -8.0F));

        ModelPartData wings = equipment.addChild("wings", ModelPartBuilder.create().uv(114, 0).mirrored()
                .cuboid(2.0F, -16.3F, -1.0F, 7.0F, 16.0F, 0.0F, new Dilation(0.0F)).mirrored(false)
                .uv(114, 16).cuboid(-9.0F, -16.3F, -1.0F, 7.0F, 16.0F, 0.0F,
                        new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));

        ModelPartData right_arm = torso.addChild("right_arm", ModelPartBuilder.create().uv(24, 23)
                .cuboid(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new Dilation(0.0F))
                .uv(24, 39).cuboid(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F,
                        new Dilation(0.5F)), ModelTransform.origin(-6.0714F, -10.35F, 0.0357F));

        ModelPartData cape = torso.addChild("cape", ModelPartBuilder.create(), ModelTransform.origin(-0.0714F, -9.65F, 0.0357F));

        ModelPartData neck_cape = cape.addChild("neck_cape", ModelPartBuilder.create().uv(30, 88)
                .cuboid(-5.0F, -2.0F, -3.0F, 10.0F, 4.0F, 6.0F,
                        new Dilation(0.0F)), ModelTransform.origin(0.0F, -1.0F, 0.0F));

        ModelPartData Cape2 = cape.addChild("Cape2", ModelPartBuilder.create(), ModelTransform.origin(0.0F, -2.5F, 3.0F));

        ModelPartData left_cape = Cape2.addChild("left_cape", ModelPartBuilder.create().uv(30, 98)
                .cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 28.0F, 0.0F,
                        new Dilation(0.0F)), ModelTransform.origin(3.0F, 0.0F, 0.0F));

        ModelPartData right_cape = Cape2.addChild("right_cape", ModelPartBuilder.create().uv(38, 98)
                .cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 28.0F, 0.0F,
                        new Dilation(0.0F)), ModelTransform.origin(-3.0F, 0.0F, 0.0F));

        ModelPartData left_arm = torso.addChild("left_arm", ModelPartBuilder.create().uv(40, 23)
                .cuboid(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new Dilation(0.0F))
                .uv(40, 39).cuboid(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F,
                        new Dilation(0.5F)), ModelTransform.origin(5.9286F, -10.35F, 0.0357F));

        ModelPartData skirt_back = torso.addChild("skirt_back", ModelPartBuilder.create().uv(16, 74)
                .cuboid(-4.0F, 0.0F, 0.0F, 8.0F, 15.0F, 0.0F,
                        new Dilation(0.0F)), ModelTransform.of(-0.0714F, -0.35F, 2.0357F, 0.0436F, 0.0F, 0.0F));

        ModelPartData skirt_front = torso.addChild("skirt_front", ModelPartBuilder.create().uv(0, 74)
                .cuboid(-4.0F, 0.0F, 0.0F, 8.0F, 15.0F, 0.0F,
                        new Dilation(0.0F)), ModelTransform.origin(-0.0714F, -0.35F, -2.0643F));

        ModelPartData lower_body = root.addChild("lower_body", ModelPartBuilder.create(), ModelTransform.origin(-0.5F, -1.0F, 0.0F));

        ModelPartData LegLeft = lower_body.addChild("left_leg", ModelPartBuilder.create().uv(15, 97)
                .cuboid(-1.6667F, 4.1667F, -1.0F, 2.0F, 8.0F, 2.0F, new Dilation(0.0F))
                .uv(13, 89).cuboid(-2.1667F, -0.8333F, -1.5F, 3.0F, 5.0F, 3.0F,
                        new Dilation(0.0F)), ModelTransform.origin(2.6667F, 0.8333F, 0.0F));

        ModelPartData SkirtLeft = LegLeft.addChild("left_skirt", ModelPartBuilder.create().uv(0, 55)
                .cuboid(-4.49F, -0.1F, -2.0F, 4.0F, 15.0F, 4.0F,
                        new Dilation(0.0F)), ModelTransform.origin(1.8333F, -0.9333F, 0.0F));

        ModelPartData LegRight = lower_body.addChild("right_leg", ModelPartBuilder.create().uv(2, 97)
                .cuboid(-0.3333F, 4.1667F, -1.0F, 2.0F, 8.0F, 2.0F, new Dilation(0.0F))
                .uv(0, 89).cuboid(-0.8333F, -0.8333F, -1.5F, 3.0F, 5.0F, 3.0F,
                        new Dilation(0.0F)), ModelTransform.origin(-2.6667F, 0.8333F, 0.0F));

        ModelPartData SkirtRight = LegRight.addChild("right_skirt", ModelPartBuilder.create().uv(16, 55)
                .cuboid(0.41F, 0.0F, -2.0F, 4.0F, 15.0F, 4.0F,
                        new Dilation(0.0F)), ModelTransform.origin(-1.7333F, -0.9333F, 0.0F));

        return TexturedModelData.of(modelData, 128, 128);
    }

    @Override
    public void setAngles(BarrowWightRenderState state) {
        super.setAngles(state);

        boolean isAttacking = false;
        if(state.attackAnimationState.isRunning()) {
            isAttacking = true;
            this.attackAnimation.apply(state.attackAnimationState, state.age, 2.0f);
        } else if(state.incantationAnimationState.isRunning()) {
            isAttacking = true;
            this.incantationAnimation.apply(state.incantationAnimationState, state.age, 1.2f);
        }

        if(!isAttacking && state.limbSwingAmplitude <= 0.1) {
            this.idleAnimation.apply(state.idleAnimationState, state.age, 0.75f);
        } else {
            this.walkingAnimation.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, 3.75F, 3.25F);
        }
    }

    @Override
    public void setArmAngle(BarrowWightRenderState state, Arm arm, MatrixStack matrices) {
        this.root.applyTransform(matrices);
        this.getArm(arm).applyTransform(matrices);
    }

    protected ModelPart getArm(Arm arm) {
        return arm == Arm.LEFT ? this.leftArm : this.rightArm;
    }

    @Override
    public ModelPart getHead() {
        return head;
    }
}
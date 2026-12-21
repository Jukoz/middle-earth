package net.sevenstars.of_beasts_and_wild_things.entity.waterfowl;

import net.minecraft.client.render.entity.animation.AnimationDefinition;
import net.minecraft.client.render.entity.animation.AnimationHelper;
import net.minecraft.client.render.entity.animation.Keyframe;
import net.minecraft.client.render.entity.animation.Transformation;

/** Generated from the asset repo's goose bbmodel. */
public final class WaterfowlAnimations {
    private WaterfowlAnimations() {}

    public static final AnimationDefinition WALK = AnimationDefinition.Builder.create(1.5F).looping()
            .addBoneAnimation("rightleg", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(40.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.8333F, AnimationHelper.createRotationalVector(-40.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.5F, AnimationHelper.createRotationalVector(40.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("rightleg", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.4583F, AnimationHelper.createTranslationalVector(0.0F, 0.5F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.8333F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("leftleg", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(-40.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.8333F, AnimationHelper.createRotationalVector(40.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.5F, AnimationHelper.createRotationalVector(-40.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("leftleg", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.8333F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.1667F, AnimationHelper.createTranslationalVector(0.0F, 0.5F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.5F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("root", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.4583F, AnimationHelper.createRotationalVector(0.0F, 7.5F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.1667F, AnimationHelper.createRotationalVector(0.0F, -5.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("headandneck", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.4583F, AnimationHelper.createRotationalVector(0.0F, -7.5F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.1667F, AnimationHelper.createRotationalVector(0.0F, 7.5F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("leftwing", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(5.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR)))
            .addBoneAnimation("rightwing", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(5.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR)))
            .build();

    public static final AnimationDefinition ATTACK = AnimationDefinition.Builder.create(1.25F).looping()
            .addBoneAnimation("root", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.25F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("leftinnerinwg", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createRotationalVector(-127.2131F, -60.609F, -78.25F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.7083F, AnimationHelper.createRotationalVector(-152.2504F, -32.9208F, -45.2818F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.9167F, AnimationHelper.createRotationalVector(-127.2131F, -60.609F, -78.25F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.25F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("leftinnerinwg", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createTranslationalVector(0.0F, -4.0F, 2.0F), Transformation.Interpolations.LINEAR),
                new Keyframe(1.25F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("rightinnerwing", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createRotationalVector(-130.3973F, 60.27F, 77.3953F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.7083F, AnimationHelper.createRotationalVector(-153.6159F, 31.8019F, 46.4661F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.9167F, AnimationHelper.createRotationalVector(-130.3973F, 60.27F, 77.3953F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.25F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("rightinnerwing", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createTranslationalVector(0.0F, -3.0F, 2.0F), Transformation.Interpolations.LINEAR),
                new Keyframe(1.25F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("headandneck", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createRotationalVector(37.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.75F, AnimationHelper.createRotationalVector(45.28F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.25F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("head", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createRotationalVector(-25.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.75F, AnimationHelper.createRotationalVector(-26.09F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createRotationalVector(-5.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.25F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("head", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, -0.5F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, -0.5F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.25F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .build();

    public static final AnimationDefinition EATING = AnimationDefinition.Builder.create(3.5F).looping()
            .addBoneAnimation("root", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.5F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("headandneck", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createRotationalVector(65.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.25F, AnimationHelper.createRotationalVector(77.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.5F, AnimationHelper.createRotationalVector(64.05F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.0F, AnimationHelper.createRotationalVector(30.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("body", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createRotationalVector(7.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.5F, AnimationHelper.createRotationalVector(7.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("leftwing", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createRotationalVector(15.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.5F, AnimationHelper.createRotationalVector(15.28F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("rightwing", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createRotationalVector(15.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.5F, AnimationHelper.createRotationalVector(15.28F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("head", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createRotationalVector(11.67F, -0.5F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createRotationalVector(-8.33F, -0.5F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.25F, AnimationHelper.createRotationalVector(-21.0177F, -7.5067F, 2.6833F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.4167F, AnimationHelper.createRotationalVector(-20.9706F, 6.5078F, -2.6776F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.5833F, AnimationHelper.createRotationalVector(-21.0177F, -7.5067F, 2.6833F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.75F, AnimationHelper.createRotationalVector(-20.9706F, 6.5078F, -2.6776F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.9167F, AnimationHelper.createRotationalVector(-21.0177F, -7.5067F, 2.6833F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.0833F, AnimationHelper.createRotationalVector(-20.9706F, 6.5078F, -2.6776F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.25F, AnimationHelper.createRotationalVector(-21.0177F, -7.5067F, 2.6833F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.5F, AnimationHelper.createRotationalVector(11.67F, -0.5F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.0F, AnimationHelper.createRotationalVector(-1.0177F, -7.5067F, 2.6833F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("head", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createTranslationalVector(0.0F, -0.5F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.5F, AnimationHelper.createTranslationalVector(0.0F, -0.5F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.5F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .build();

    public static final AnimationDefinition WINGCLEAN = AnimationDefinition.Builder.create(3.75F).looping()
            .addBoneAnimation("rightwing", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5833F, AnimationHelper.createRotationalVector(-40.0F, 0.0F, 60.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.9167F, AnimationHelper.createRotationalVector(-55.0F, 0.0F, 60.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.7917F, AnimationHelper.createRotationalVector(-55.0F, 0.0F, 60.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.75F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("rightwing", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.75F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("headandneck", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.9167F, AnimationHelper.createRotationalVector(99.6826F, 64.8081F, 64.1383F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.7917F, AnimationHelper.createRotationalVector(99.6826F, 64.8081F, 64.1383F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.75F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("headandneck", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.9167F, AnimationHelper.createTranslationalVector(0.0F, -1.0F, -2.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.7917F, AnimationHelper.createTranslationalVector(0.0F, -1.0F, -2.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.75F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("head", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.2083F, AnimationHelper.createRotationalVector(17.1097F, -3.7317F, 11.9384F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.5F, AnimationHelper.createRotationalVector(17.1097F, 3.7317F, -11.9384F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.7917F, AnimationHelper.createRotationalVector(17.1097F, -3.7317F, 11.9384F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.0833F, AnimationHelper.createRotationalVector(17.1097F, 3.7317F, -11.9384F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.4167F, AnimationHelper.createRotationalVector(17.1097F, -3.7317F, 11.9384F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.7083F, AnimationHelper.createRotationalVector(17.1097F, 3.7317F, -11.9384F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.7917F, AnimationHelper.createRotationalVector(17.1097F, -3.7317F, 11.9384F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.75F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("head", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.9167F, AnimationHelper.createTranslationalVector(0.0F, -0.2F, -0.39F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.2083F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, -0.5F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.7917F, AnimationHelper.createTranslationalVector(0.0F, -0.2F, -0.39F), Transformation.Interpolations.CUBIC),
                new Keyframe(3.75F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .build();

    public static final AnimationDefinition WINGRUFFLE = AnimationDefinition.Builder.create(1.0833F).looping()
            .addBoneAnimation("leftinnerinwg", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.25F, AnimationHelper.createRotationalVector(17.5F, 0.0F, -37.5F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5417F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.7917F, AnimationHelper.createRotationalVector(17.5F, 0.0F, -37.5F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0833F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("rightinnerwing", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.25F, AnimationHelper.createRotationalVector(17.5F, 0.0F, 37.5F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5417F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.7917F, AnimationHelper.createRotationalVector(17.5F, 0.0F, 37.5F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0833F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .build();

    public static final AnimationDefinition SWIM = AnimationDefinition.Builder.create(2.0F).looping()
            .addBoneAnimation("rightleg", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(47.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createRotationalVector(-12.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.0F, AnimationHelper.createRotationalVector(47.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("leftleg", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(-12.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createRotationalVector(47.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.0F, AnimationHelper.createRotationalVector(-12.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("root", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, -4.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("leftwing", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(12.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("rightwing", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(12.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("head", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("headandneck", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 10.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createRotationalVector(0.0F, -10.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.0F, AnimationHelper.createRotationalVector(0.0F, 10.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .build();

    public static final AnimationDefinition EATINGINZEWATER = AnimationDefinition.Builder.create(2.0F).looping()
            .addBoneAnimation("rightleg", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(47.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createRotationalVector(-12.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.0F, AnimationHelper.createRotationalVector(47.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("leftleg", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(-12.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createRotationalVector(47.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.0F, AnimationHelper.createRotationalVector(-12.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("root", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, -4.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createTranslationalVector(0.0F, -4.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.0F, AnimationHelper.createTranslationalVector(0.0F, -4.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("leftwing", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(12.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("rightwing", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(12.5F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("head", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createRotationalVector(-45.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.625F, AnimationHelper.createRotationalVector(-41.5594F, -11.6502F, 4.5618F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.875F, AnimationHelper.createRotationalVector(-37.2004F, 13.5445F, -5.5321F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.125F, AnimationHelper.createRotationalVector(-41.5594F, -11.6502F, 4.5618F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.375F, AnimationHelper.createRotationalVector(-37.2004F, 13.5445F, -5.5321F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.5F, AnimationHelper.createRotationalVector(-20.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .addBoneAnimation("head", new Transformation(Transformation.Targets.MOVE_ORIGIN,
                new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
                new Keyframe(0.5F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, -0.5F), Transformation.Interpolations.LINEAR),
                new Keyframe(1.5F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, -0.5F), Transformation.Interpolations.LINEAR)))
            .addBoneAnimation("headandneck", new Transformation(Transformation.Targets.ROTATE,
                new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.5F, AnimationHelper.createRotationalVector(97.5F, -3.75F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(0.75F, AnimationHelper.createRotationalVector(107.0955F, -13.6734F, -2.9335F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.0F, AnimationHelper.createRotationalVector(108.3384F, 7.3834F, 4.0254F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.25F, AnimationHelper.createRotationalVector(107.0955F, -13.6734F, -2.9335F), Transformation.Interpolations.CUBIC),
                new Keyframe(1.5F, AnimationHelper.createRotationalVector(97.5F, -3.75F, 0.0F), Transformation.Interpolations.CUBIC),
                new Keyframe(2.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC)))
            .build();
}

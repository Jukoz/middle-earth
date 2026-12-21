package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.render.entity.animation.*;

// Keyframe animations for the isopod.
public class IsopodAnimations {
    public static final AnimationDefinition WALK = AnimationDefinition.Builder.create(1.0F).looping()
        .addBoneAnimation("left_leg1", c0())
        .addBoneAnimation("left_leg2", c1())
        .addBoneAnimation("left_leg3", c2())
        .addBoneAnimation("left_leg4", c3())
        .addBoneAnimation("left_leg5", c4())
        .addBoneAnimation("right_leg1", c5())
        .addBoneAnimation("right_leg4", c6())
        .addBoneAnimation("right_leg2", c7())
        .addBoneAnimation("right_leg3", c8())
        .addBoneAnimation("right_leg5", c9())
        .addBoneAnimation("root", c10())
        .addBoneAnimation("root", c11())
        .build();

    public static final AnimationDefinition BALL = AnimationDefinition.Builder.create(4.7083F).looping()
        .addBoneAnimation("uncurled", c12())
        .addBoneAnimation("uncurled", c13())
        .addBoneAnimation("uncurled", c14())
        .addBoneAnimation("curled", c15())
        .addBoneAnimation("curled", c16())
        .addBoneAnimation("head2", c17())
        .addBoneAnimation("antennal2", c18())
        .build();

    private static Transformation c0() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.25F, AnimationHelper.createRotationalVector(0.0F, 20.0F, -40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(11.792F, 16.2701F, -3.3085F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.75F, AnimationHelper.createRotationalVector(11.751F, -15.5814F, -9.854F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -40.0F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c1() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 20.0F, -40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.25F, AnimationHelper.createRotationalVector(11.792F, 16.2701F, -3.3085F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(11.751F, -15.5814F, -9.854F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.75F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(0.0F, 20.0F, -40.0F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c2() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(11.792F, 16.2701F, -3.3085F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.25F, AnimationHelper.createRotationalVector(11.751F, -15.5814F, -9.854F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.75F, AnimationHelper.createRotationalVector(0.0F, 20.0F, -40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(11.792F, 16.2701F, -3.3085F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c3() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(11.751F, -15.5814F, -9.854F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.25F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(0.0F, 20.0F, -40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.75F, AnimationHelper.createRotationalVector(11.792F, 16.2701F, -3.3085F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(11.751F, -15.5814F, -9.854F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c4() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.25F, AnimationHelper.createRotationalVector(0.0F, 20.0F, -40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(11.792F, 16.2701F, -3.3085F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.75F, AnimationHelper.createRotationalVector(11.751F, -15.5814F, -9.854F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -40.0F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c5() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(11.792F, -16.2701F, 3.3085F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.25F, AnimationHelper.createRotationalVector(11.751F, 15.5814F, 9.854F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.75F, AnimationHelper.createRotationalVector(0.0F, -20.0F, 40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(11.792F, -16.2701F, 3.3085F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c6() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, -20.0F, 40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.25F, AnimationHelper.createRotationalVector(11.792F, -16.2701F, 3.3085F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(11.751F, 15.5814F, 9.854F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.75F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(0.0F, -20.0F, 40.0F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c7() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(11.751F, 15.5814F, 9.854F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.25F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(0.0F, -20.0F, 40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.75F, AnimationHelper.createRotationalVector(11.792F, -16.2701F, 3.3085F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(11.751F, 15.5814F, 9.854F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c8() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.25F, AnimationHelper.createRotationalVector(0.0F, -20.0F, 40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(11.792F, -16.2701F, 3.3085F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.75F, AnimationHelper.createRotationalVector(11.751F, 15.5814F, 9.854F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 40.0F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c9() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(11.792F, -16.2701F, 3.3085F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.25F, AnimationHelper.createRotationalVector(11.751F, 15.5814F, 9.854F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.75F, AnimationHelper.createRotationalVector(0.0F, -20.0F, 40.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(11.792F, -16.2701F, 3.3085F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c10() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.1091F, -2.4976F, -2.5024F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(0.218F, 2.4905F, 5.0047F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(0.1091F, -2.4976F, -2.5024F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c11() {
        return new Transformation(Transformation.Targets.MOVE_ORIGIN,
            new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 0.3F, 0.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.25F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createTranslationalVector(0.0F, 0.3F, 0.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.75F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(1.0F, AnimationHelper.createTranslationalVector(0.0F, 0.3F, 0.0F), Transformation.Interpolations.CUBIC));
    }

    private static Transformation c12() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.3333F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.4167F, AnimationHelper.createRotationalVector(-15.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(20.0F, 0.0F, 0.0F), Transformation.Interpolations.CUBIC),
            new Keyframe(4.125F, AnimationHelper.createRotationalVector(-22.25F, 0.0F, -1.99F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.2083F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -2.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.25F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -0.5F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.2917F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 1.25F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.375F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 2.5F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.4167F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 2.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -0.43F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.5417F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -0.8F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.625F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -0.3F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.6667F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c13() {
        return new Transformation(Transformation.Targets.MOVE_ORIGIN,
            new Keyframe(0.2917F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.3333F, AnimationHelper.createTranslationalVector(0.0F, 6.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.4583F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.0F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.0833F, AnimationHelper.createTranslationalVector(0.0F, 0.65F, -5.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.3333F, AnimationHelper.createTranslationalVector(0.0F, 2.6F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.375F, AnimationHelper.createTranslationalVector(0.0F, 2.5F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.4583F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.5417F, AnimationHelper.createTranslationalVector(0.0F, 0.9F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.5833F, AnimationHelper.createTranslationalVector(0.0F, 0.85F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.6667F, AnimationHelper.createTranslationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c14() {
        return new Transformation(Transformation.Targets.SCALE,
            new Keyframe(0.5F, AnimationHelper.createScalingVector(1.0F, 1.0F, 1.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.5417F, AnimationHelper.createScalingVector(0.06F, 0.06F, 0.06F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.5833F, AnimationHelper.createScalingVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.625F, AnimationHelper.createScalingVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.0F, AnimationHelper.createScalingVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.0417F, AnimationHelper.createScalingVector(0.06F, 0.06F, 0.06F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.0833F, AnimationHelper.createScalingVector(0.2F, 0.2F, 0.2F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.1667F, AnimationHelper.createScalingVector(0.8F, 0.8F, 0.8F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.2083F, AnimationHelper.createScalingVector(0.94F, 0.94F, 0.94F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.25F, AnimationHelper.createScalingVector(1.0F, 1.0F, 1.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c15() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.1F, AnimationHelper.createRotationalVector(0.3136F, 0.0F, 1.0396F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.2F, AnimationHelper.createRotationalVector(0.6237F, 0.0F, 2.0337F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.3F, AnimationHelper.createRotationalVector(0.9271F, 0.0F, 2.9389F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.4F, AnimationHelper.createRotationalVector(1.2202F, 0.0F, 3.7157F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(1.5F, 0.0F, 4.3301F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.6F, AnimationHelper.createRotationalVector(1.7634F, 0.0F, 4.7553F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.7F, AnimationHelper.createRotationalVector(2.0074F, 0.0F, 4.9726F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.8F, AnimationHelper.createRotationalVector(2.2294F, 0.0F, 4.9726F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.9F, AnimationHelper.createRotationalVector(2.4271F, 0.0F, 4.7553F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(2.5981F, 0.0F, 4.3301F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.1F, AnimationHelper.createRotationalVector(2.7406F, 0.0F, 3.7157F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.2F, AnimationHelper.createRotationalVector(2.8532F, 0.0F, 2.9389F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.3F, AnimationHelper.createRotationalVector(2.9344F, 0.0F, 2.0337F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.4F, AnimationHelper.createRotationalVector(2.9836F, 0.0F, 1.0396F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.5F, AnimationHelper.createRotationalVector(3.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.6F, AnimationHelper.createRotationalVector(2.9836F, 0.0F, -1.0396F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.7F, AnimationHelper.createRotationalVector(2.9344F, 0.0F, -2.0337F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.8F, AnimationHelper.createRotationalVector(2.8532F, 0.0F, -2.9389F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.9F, AnimationHelper.createRotationalVector(2.7406F, 0.0F, -3.7157F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.0F, AnimationHelper.createRotationalVector(2.5981F, 0.0F, -4.3301F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.1F, AnimationHelper.createRotationalVector(2.4271F, 0.0F, -4.7553F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.2F, AnimationHelper.createRotationalVector(2.2294F, 0.0F, -4.9726F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.3F, AnimationHelper.createRotationalVector(2.0074F, 0.0F, -4.9726F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.4F, AnimationHelper.createRotationalVector(1.7634F, 0.0F, -4.7553F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.5F, AnimationHelper.createRotationalVector(1.5F, 0.0F, -4.3301F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.6F, AnimationHelper.createRotationalVector(1.2202F, 0.0F, -3.7157F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.7F, AnimationHelper.createRotationalVector(0.9271F, 0.0F, -2.9389F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.8F, AnimationHelper.createRotationalVector(0.6237F, 0.0F, -2.0337F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.9F, AnimationHelper.createRotationalVector(0.3136F, 0.0F, -1.0396F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.1F, AnimationHelper.createRotationalVector(-0.3136F, 0.0F, 1.0396F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.2F, AnimationHelper.createRotationalVector(-0.6237F, 0.0F, 2.0337F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.3F, AnimationHelper.createRotationalVector(-0.9271F, 0.0F, 2.9389F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.4F, AnimationHelper.createRotationalVector(-1.2202F, 0.0F, 3.7157F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.5F, AnimationHelper.createRotationalVector(-1.5F, 0.0F, 4.3301F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.6F, AnimationHelper.createRotationalVector(-1.7634F, 0.0F, 4.7553F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.7F, AnimationHelper.createRotationalVector(-0.2007F, 0.0F, -1.8413F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.8F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -2.5981F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.9F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 2.5981F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.1F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 2.5981F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.2F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.3F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -2.5981F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.4F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -2.5981F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.6F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 2.5981F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.7F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 2.5981F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c16() {
        return new Transformation(Transformation.Targets.SCALE,
            new Keyframe(0.4167F, AnimationHelper.createScalingVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.4583F, AnimationHelper.createScalingVector(0.06F, 0.06F, 0.06F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.5F, AnimationHelper.createScalingVector(0.2F, 0.2F, 0.2F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.5833F, AnimationHelper.createScalingVector(0.8F, 0.8F, 0.8F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.625F, AnimationHelper.createScalingVector(0.94F, 0.94F, 0.94F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.6667F, AnimationHelper.createScalingVector(1.0F, 1.0F, 1.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.9583F, AnimationHelper.createScalingVector(1.0F, 1.0F, 1.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.0F, AnimationHelper.createScalingVector(1.2F, 1.2F, 1.2F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.0417F, AnimationHelper.createScalingVector(1.3F, 1.3F, 1.3F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.125F, AnimationHelper.createScalingVector(1.0F, 1.0F, 1.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.1667F, AnimationHelper.createScalingVector(0.8F, 0.8F, 0.8F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.2083F, AnimationHelper.createScalingVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c17() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(3.5417F, AnimationHelper.createRotationalVector(0.0F, 5.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c18() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.1F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.2F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.3F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.4F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.6F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.7F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.8F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(0.9F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.1F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -5.4857F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.2F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 19.0211F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.3F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -19.0211F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.4F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 11.7557F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.6F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.7F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.8F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(1.9F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.1F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.2F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.3F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.4F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.6F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.7F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.8F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(2.9F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.1F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.2F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.3F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.4F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.6F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.7F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.8F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(3.9F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.1F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.2F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.3F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.4F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.5F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.6F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR),
            new Keyframe(4.7F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }
}

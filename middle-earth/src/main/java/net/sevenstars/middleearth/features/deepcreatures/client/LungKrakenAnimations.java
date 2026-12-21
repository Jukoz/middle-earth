package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.render.entity.animation.*;

// Keyframe animations for the Lung Kraken.
public class LungKrakenAnimations {
    public static final AnimationDefinition IDLE = AnimationDefinition.Builder.create(0.05F)
        .addBoneAnimation("torso", c0())
        .addBoneAnimation("torso", c1())
        .addBoneAnimation("neck", c2())
        .addBoneAnimation("skull", c3())
        .addBoneAnimation("jaw", c4())
        .addBoneAnimation("tail", c5())
        .addBoneAnimation("leftleg", c6())
        .addBoneAnimation("leftleg2", c7())
        .addBoneAnimation("leftleg3", c8())
        .addBoneAnimation("leftleg4", c9())
        .addBoneAnimation("leftleg5", c10())
        .addBoneAnimation("leftleg6", c11())
        .addBoneAnimation("leftleg7", c12())
        .addBoneAnimation("leftleg8", c13())
        .addBoneAnimation("leftleg9", c14())
        .addBoneAnimation("leftleg10", c15())
        .addBoneAnimation("leftleg11", c16())
        .addBoneAnimation("leftleg12", c17())
        .addBoneAnimation("leftleg13", c18())
        .addBoneAnimation("leftleg14", c19())
        .addBoneAnimation("legscore", c20())
        .addBoneAnimation("legscore2", c21())
        .addBoneAnimation("tail2", c22())
        .addBoneAnimation("tail3", c23())
        .addBoneAnimation("tail5", c24())
        .addBoneAnimation("tail6", c25())
        .addBoneAnimation("tail4", c26())
        .addBoneAnimation("leftwhisker", c27())
        .addBoneAnimation("leftwhisker2", c28())
        .addBoneAnimation("frontwhisker", c29())
        .addBoneAnimation("rightwhisker2", c30())
        .addBoneAnimation("rightwhisker", c31())
        .addBoneAnimation("jawwhisker", c32())
        .addBoneAnimation("jawwhisker2", c33())
        .addBoneAnimation("muscle", c34())
        .addBoneAnimation("muscle", c35())
        .addBoneAnimation("rightleg7", c36())
        .addBoneAnimation("rightleg8", c37())
        .addBoneAnimation("rightleg9", c38())
        .addBoneAnimation("rightleg10", c39())
        .addBoneAnimation("rightleg11", c40())
        .addBoneAnimation("rightleg12", c41())
        .addBoneAnimation("rightleg", c42())
        .addBoneAnimation("rightleg2", c43())
        .addBoneAnimation("rightleg3", c44())
        .addBoneAnimation("rightleg4", c45())
        .addBoneAnimation("rightleg5", c46())
        .addBoneAnimation("rightleg6", c47())
        .addBoneAnimation("rightleg13", c48())
        .addBoneAnimation("rightleg14", c49())
        .build();

    public static final AnimationDefinition POSE = AnimationDefinition.Builder.create(0.05F)
        .addBoneAnimation("torso", c50())
        .addBoneAnimation("neck", c51())
        .addBoneAnimation("skull", c52())
        .addBoneAnimation("jaw", c53())
        .addBoneAnimation("tail", c54())
        .addBoneAnimation("leftleg", c55())
        .addBoneAnimation("leftleg2", c56())
        .addBoneAnimation("leftleg3", c57())
        .addBoneAnimation("leftleg4", c58())
        .addBoneAnimation("leftleg5", c59())
        .addBoneAnimation("leftleg6", c60())
        .addBoneAnimation("leftleg13", c61())
        .addBoneAnimation("leftleg7", c62())
        .addBoneAnimation("leftleg8", c63())
        .addBoneAnimation("leftleg9", c64())
        .addBoneAnimation("leftleg10", c65())
        .addBoneAnimation("leftleg11", c66())
        .addBoneAnimation("leftleg12", c67())
        .addBoneAnimation("leftleg14", c68())
        .addBoneAnimation("tail2", c69())
        .addBoneAnimation("tail3", c70())
        .addBoneAnimation("rightleg7", c71())
        .addBoneAnimation("rightleg8", c72())
        .addBoneAnimation("rightleg9", c73())
        .addBoneAnimation("rightleg10", c74())
        .addBoneAnimation("rightleg11", c75())
        .addBoneAnimation("rightleg12", c76())
        .addBoneAnimation("rightleg", c77())
        .addBoneAnimation("rightleg2", c78())
        .addBoneAnimation("rightleg3", c79())
        .addBoneAnimation("rightleg4", c80())
        .addBoneAnimation("rightleg5", c81())
        .addBoneAnimation("rightleg6", c82())
        .addBoneAnimation("rightleg13", c83())
        .addBoneAnimation("rightleg14", c84())
        .addBoneAnimation("frontwhisker", c85())
        .addBoneAnimation("leftwhisker", c86())
        .addBoneAnimation("rightwhisker", c87())
        .addBoneAnimation("leftwhisker2", c88())
        .addBoneAnimation("rightwhisker2", c89())
        .addBoneAnimation("muscle", c90())
        .addBoneAnimation("muscle", c91())
        .addBoneAnimation("jawwhisker", c92())
        .addBoneAnimation("jawwhisker2", c93())
        .addBoneAnimation("tail4", c94())
        .addBoneAnimation("tail5", c95())
        .addBoneAnimation("tail6", c96())
        .build();

    private static Transformation c0() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(50.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c1() {
        return new Transformation(Transformation.Targets.MOVE_ORIGIN,
            new Keyframe(0.0F, AnimationHelper.createTranslationalVector(0.0F, 30.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c2() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(9.769F, -4.2936F, 6.1552F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c3() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(2.6212F, -17.4828F, -0.7879F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c4() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-52.5F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c5() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-20.3362F, 7.734F, -0.7804F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c6() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(27.7258F, 33.6013F, 43.5228F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c7() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(2.5F, 7.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c8() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-17.8682F, 31.9172F, 13.7775F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c9() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-19.8051F, 13.5418F, -16.3472F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c10() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-40.0F, -7.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c11() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-2.5826F, 4.5796F, 3.2216F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c12() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-14.8954F, 9.2781F, 13.3369F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c13() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(12.3234F, 9.2734F, 25.4909F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c14() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-23.0604F, 32.3436F, 18.8753F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c15() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-34.7201F, 0.9509F, 4.6331F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c16() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-22.5F, -7.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c17() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-12.5F, -7.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c18() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(8.4632F, 4.2763F, -5.703F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c19() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(7.5F, -7.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c20() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(17.5F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c21() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(17.5F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c22() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-18.4436F, -21.4007F, 7.6257F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c23() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-18.415F, -31.8038F, 8.0482F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c24() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 30.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c25() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 37.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c26() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 12.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c27() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -60.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c28() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -35.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c29() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-72.5F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c30() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 42.5F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c31() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 57.5F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c32() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -50.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c33() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 55.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c34() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(27.5F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c35() {
        return new Transformation(Transformation.Targets.SCALE,
            new Keyframe(0.0F, AnimationHelper.createScalingVector(1.0F, 1.3F, 0.6F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c36() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(39.5584F, -29.8898F, -62.0715F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c37() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-20.1287F, -18.3228F, -13.8593F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c38() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(14.5124F, -11.3026F, 5.4651F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c39() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(12.7799F, 0.9509F, 4.6331F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c40() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(18.2949F, -5.1921F, -7.1806F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c41() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(20.0F, -7.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c42() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(47.8872F, -32.8109F, -42.3593F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c43() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-32.3127F, -22.4428F, 11.8504F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c44() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-23.145F, -14.7194F, -9.1736F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c45() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-16.8443F, 6.1057F, 5.0212F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c46() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(15.6969F, -11.3711F, -7.509F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c47() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(18.4398F, -19.3335F, -4.17F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c48() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(27.8869F, -14.7386F, -2.0019F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c49() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(25.0F, -7.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c50() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-15.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c51() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(8.6748F, -5.069F, -9.0786F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c52() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(10.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c53() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-30.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c54() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(7.7614F, 14.8687F, 2.0031F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c55() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(11.5084F, 29.4987F, 5.7251F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c56() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(4.2804F, 1.98F, -1.5892F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c57() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(8.5123F, 4.0725F, -3.0289F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c58() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(6.4019F, 3.013F, -2.328F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c59() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-12.5F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c60() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-17.6417F, -7.151F, 2.2671F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c61() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-28.3216F, -13.2721F, 7.0531F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c62() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-7.2491F, 7.8328F, -0.06F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c63() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(10.6682F, 9.1725F, -4.4494F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c64() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(7.5F, 12.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c65() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(5.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c66() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-20.4458F, -11.7351F, 4.3361F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c67() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-32.2587F, -17.4313F, -1.5741F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c68() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, -30.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c69() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(10.2614F, 14.8687F, 2.0031F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c70() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(7.7614F, 14.8687F, 2.0031F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c71() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-1.2292F, -2.6805F, 16.454F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c72() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(10.6682F, 9.1725F, -4.4494F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c73() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(7.5F, 12.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c74() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(5.0F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c75() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-22.31F, -25.7154F, 10.0954F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c76() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-32.2587F, -17.4313F, -1.5741F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c77() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(9.3947F, 1.5281F, 20.5363F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c78() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(4.3097F, 6.966F, -1.2137F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c79() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(8.6656F, 11.4886F, -1.8992F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c80() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(6.4019F, 3.013F, -2.328F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c81() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-12.9264F, -14.6364F, 3.3191F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c82() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-17.6417F, -7.151F, 2.2671F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c83() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-33.2713F, -32.6821F, 19.5099F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c84() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, -30.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c85() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-82.5F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c86() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -65.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c87() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 75.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c88() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -52.5F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c89() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 57.5F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c90() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(22.5F, 0.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c91() {
        return new Transformation(Transformation.Targets.SCALE,
            new Keyframe(0.0F, AnimationHelper.createScalingVector(1.0F, 0.7F, 0.7F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c92() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, -37.5F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c93() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, 0.0F, 47.5F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c94() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-17.5F, -20.0F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c95() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(-20.0F, -22.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }

    private static Transformation c96() {
        return new Transformation(Transformation.Targets.ROTATE,
            new Keyframe(0.0F, AnimationHelper.createRotationalVector(0.0F, -32.5F, 0.0F), Transformation.Interpolations.LINEAR));
    }
}

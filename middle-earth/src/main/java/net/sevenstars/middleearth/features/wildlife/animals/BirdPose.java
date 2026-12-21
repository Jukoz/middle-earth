package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.client.model.ModelPart;
import net.minecraft.util.math.MathHelper;

// Shared by the heron and thrush models: their wings are built spread and folded by the rest pose, so flight is a blend
// from each part's rest angles to its flight angles. Wing tips only show once the wing is mostly open.
final class BirdPose {
    private BirdPose() {
    }

    static void blend(ModelPart part, float open, float pitch, float yaw, float roll) {
        part.pitch = MathHelper.lerp(open, part.pitch, pitch);
        part.yaw = MathHelper.lerp(open, part.yaw, yaw);
        part.roll = MathHelper.lerp(open, part.roll, roll);
    }

    // left/right wing + tip, spread by open and beating with flap (radians, + lifts both tips)
    static void wings(ModelPart left, ModelPart leftTip, ModelPart right, ModelPart rightTip, float open, float flap, float tipLag) {
        blend(left, open, 0, 0, -flap * open);
        blend(right, open, 0, 0, flap * open);
        leftTip.roll = -tipLag * open;
        rightTip.roll = tipLag * open;
        leftTip.visible = rightTip.visible = open > 0.5F;
    }
}
